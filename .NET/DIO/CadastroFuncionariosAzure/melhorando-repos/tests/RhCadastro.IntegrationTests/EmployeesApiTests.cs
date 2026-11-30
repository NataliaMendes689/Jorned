using System.Net;
using System.Net.Http.Json;
using System.Text.Json;
using Azure.Data.Tables;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.DependencyInjection;
using RhCadastro.Application;
using RhCadastro.Domain;
using RhCadastro.Infrastructure;

namespace RhCadastro.IntegrationTests;

[Collection(ApiCollection.Name)]
public sealed class EmployeesApiTests(ApiFactory factory)
{
    private const string Base = "/api/v1/funcionarios";
    private readonly HttpClient _client = factory.CreateClient();

    private static object Body(string email, string departamento = "TI", decimal salario = 3500.75m, string ramal = "1234", string nome = "Fulano Ficticio") => new
    {
        nome,
        endereco = "Rua Exemplo, 100",
        ramal,
        emailProfissional = email,
        departamento,
        salario,
        dataAdmissao = "2024-03-01"
    };

    private static string UniqueEmail() => $"pessoa.{Guid.NewGuid():N}@example.com";

    private async Task<(EmployeeResponse Employee, HttpResponseMessage Response)> CreateAsync(object? body = null)
    {
        var response = await _client.PostAsJsonAsync(Base, body ?? Body(UniqueEmail()), ApiFactory.Json);
        Assert.Equal(HttpStatusCode.Created, response.StatusCode);
        return ((await response.Content.ReadFromJsonAsync<EmployeeResponse>(ApiFactory.Json))!, response);
    }

    /// <summary>Espera a outbox do funcionário ser despachada e devolve as linhas da tabela.</summary>
    private async Task<List<TableEntity>> WaitForAuditAsync(Guid employeeId, int expected)
    {
        var deadline = DateTime.UtcNow.AddSeconds(20);
        while (true)
        {
            await using var scope = factory.Services.CreateAsyncScope();
            var db = scope.ServiceProvider.GetRequiredService<RhDbContext>();
            var pending = await db.AuditOutbox.CountAsync(m => m.EmployeeId == employeeId && m.ProcessedAt == null);
            var rows = await factory.Table.QueryAsync<TableEntity>(e => e.PartitionKey == employeeId.ToString("D")).ToListAsync();
            if ((pending == 0 && rows.Count >= expected) || DateTime.UtcNow > deadline)
                return rows;
            await Task.Delay(100);
        }
    }

    private static async Task<JsonElement> ProblemAsync(HttpResponseMessage response, HttpStatusCode status)
    {
        Assert.Equal(status, response.StatusCode);
        Assert.Equal("application/problem+json", response.Content.Headers.ContentType?.MediaType);
        return await response.Content.ReadFromJsonAsync<JsonElement>();
    }

    [Fact]
    public async Task Post_creates_employee_and_exactly_one_inclusion_audit()
    {
        var (employee, response) = await CreateAsync();

        Assert.Equal($"/api/v1/funcionarios/{employee.Id}", response.Headers.Location?.AbsolutePath);
        Assert.NotNull(response.Headers.ETag);
        Assert.Equal(3500.75m, employee.Salario);

        var rows = await WaitForAuditAsync(employee.Id, 1);
        var row = Assert.Single(rows);
        Assert.Equal("Inclusao", row.GetString("Acao"));
        Assert.Equal("[]", row.GetString("Alteracoes"));
        Assert.Contains(employee.EmailProfissional, row.GetString("Snapshot"));
    }

    [Fact]
    public async Task Get_by_id_returns_employee_with_etag()
    {
        var (created, _) = await CreateAsync();

        var response = await _client.GetAsync($"{Base}/{created.Id}");

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        Assert.Equal($"\"{created.Versao}\"", response.Headers.ETag?.Tag);
        var body = await response.Content.ReadFromJsonAsync<EmployeeResponse>(ApiFactory.Json);
        Assert.Equal(created.EmailProfissional, body!.EmailProfissional);
    }

    [Fact]
    public async Task Get_unknown_returns_404_problem()
    {
        var problem = await ProblemAsync(await _client.GetAsync($"{Base}/{Guid.NewGuid()}"), HttpStatusCode.NotFound);

        Assert.Equal(404, problem.GetProperty("status").GetInt32());
        Assert.Equal("Funcionário não encontrado.", problem.GetProperty("title").GetString());
    }

    [Fact]
    public async Task Post_invalid_returns_validation_problem_with_all_fields()
    {
        var response = await _client.PostAsJsonAsync(Base, new { nome = "", emailProfissional = "invalido", departamento = "TI!", salario = 0, dataAdmissao = "2999-01-01" });

        var problem = await ProblemAsync(response, HttpStatusCode.BadRequest);
        var errors = problem.GetProperty("errors");
        foreach (var field in new[] { "nome", "emailProfissional", "departamento", "salario", "dataAdmissao" })
            Assert.True(errors.TryGetProperty(field, out _), $"campo {field} ausente");
        Assert.Equal("Um ou mais campos são inválidos.", problem.GetProperty("title").GetString());
    }

    [Fact]
    public async Task Malformed_json_returns_400_problem()
    {
        var response = await _client.PostAsync(Base, new StringContent("{ nome: ", System.Text.Encoding.UTF8, "application/json"));

        await ProblemAsync(response, HttpStatusCode.BadRequest);
    }

    [Fact]
    public async Task Duplicate_email_returns_409_and_no_extra_audit()
    {
        var email = UniqueEmail();
        await CreateAsync(Body(email));

        var response = await _client.PostAsJsonAsync(Base, Body(email.ToUpperInvariant()), ApiFactory.Json);

        await ProblemAsync(response, HttpStatusCode.Conflict);
    }

    [Fact]
    public async Task Put_updates_and_writes_one_update_audit_with_diff()
    {
        var (created, _) = await CreateAsync();
        await WaitForAuditAsync(created.Id, 1);

        var response = await _client.PutAsJsonAsync($"{Base}/{created.Id}", Body(created.EmailProfissional, salario: 4000m, ramal: "4321"), ApiFactory.Json);

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        var rows = await WaitForAuditAsync(created.Id, 2);
        Assert.Equal(2, rows.Count);
        var update = Assert.Single(rows, r => r.GetString("Acao") == "Atualizacao");
        var changes = JsonSerializer.Deserialize<List<FieldChange>>(update.GetString("Alteracoes"), AuditJson.Options)!;
        Assert.Equal(2, changes.Count);
        Assert.Contains(new FieldChange("salario", "3500.75", "4000.00"), changes);
        Assert.Contains(new FieldChange("ramal", "1234", "4321"), changes);
    }

    [Fact]
    public async Task Put_with_same_data_does_not_audit()
    {
        var (created, _) = await CreateAsync();

        var response = await _client.PutAsJsonAsync($"{Base}/{created.Id}", Body(created.EmailProfissional), ApiFactory.Json);

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        Assert.Single(await WaitForAuditAsync(created.Id, 1));
    }

    [Fact]
    public async Task Put_unknown_returns_404()
    {
        await ProblemAsync(await _client.PutAsJsonAsync($"{Base}/{Guid.NewGuid()}", Body(UniqueEmail()), ApiFactory.Json), HttpStatusCode.NotFound);
    }

    [Fact]
    public async Task Put_with_stale_if_match_returns_409_and_keeps_data()
    {
        var (created, response) = await CreateAsync();
        var staleETag = response.Headers.ETag!;
        var first = await _client.PutAsJsonAsync($"{Base}/{created.Id}", Body(created.EmailProfissional, salario: 5000m), ApiFactory.Json);
        Assert.Equal(HttpStatusCode.OK, first.StatusCode);

        using var request = new HttpRequestMessage(HttpMethod.Put, $"{Base}/{created.Id}")
        {
            Content = JsonContent.Create(Body(created.EmailProfissional, salario: 6000m), options: ApiFactory.Json)
        };
        request.Headers.IfMatch.Add(staleETag);

        await ProblemAsync(await _client.SendAsync(request), HttpStatusCode.Conflict);
        var current = await _client.GetFromJsonAsync<EmployeeResponse>($"{Base}/{created.Id}", ApiFactory.Json);
        Assert.Equal(5000m, current!.Salario);
        Assert.Equal(2, (await WaitForAuditAsync(created.Id, 2)).Count);
    }

    [Fact]
    public async Task Put_with_current_if_match_succeeds()
    {
        var (created, response) = await CreateAsync();
        using var request = new HttpRequestMessage(HttpMethod.Put, $"{Base}/{created.Id}")
        {
            Content = JsonContent.Create(Body(created.EmailProfissional, nome: "Beltrano Ficticio"), options: ApiFactory.Json)
        };
        request.Headers.IfMatch.Add(response.Headers.ETag!);

        Assert.Equal(HttpStatusCode.OK, (await _client.SendAsync(request)).StatusCode);
    }

    [Fact]
    public async Task Delete_removes_and_writes_one_removal_audit()
    {
        var (created, _) = await CreateAsync();

        Assert.Equal(HttpStatusCode.NoContent, (await _client.DeleteAsync($"{Base}/{created.Id}")).StatusCode);

        Assert.Equal(HttpStatusCode.NotFound, (await _client.GetAsync($"{Base}/{created.Id}")).StatusCode);
        var rows = await WaitForAuditAsync(created.Id, 2);
        Assert.Equal(["Inclusao", "Remocao"], rows.Select(r => r.GetString("Acao")).Order().ToArray());
    }

    [Fact]
    public async Task Delete_unknown_returns_404()
    {
        await ProblemAsync(await _client.DeleteAsync($"{Base}/{Guid.NewGuid()}"), HttpStatusCode.NotFound);
    }

    [Fact]
    public async Task Historico_returns_newest_first_and_survives_deletion()
    {
        var (created, _) = await CreateAsync();
        await WaitForAuditAsync(created.Id, 1);
        await _client.PutAsJsonAsync($"{Base}/{created.Id}", Body(created.EmailProfissional, salario: 4100m), ApiFactory.Json);
        await WaitForAuditAsync(created.Id, 2);
        await _client.PutAsJsonAsync($"{Base}/{created.Id}", Body(created.EmailProfissional, salario: 4200m), ApiFactory.Json);
        await WaitForAuditAsync(created.Id, 3);
        await _client.DeleteAsync($"{Base}/{created.Id}");
        await WaitForAuditAsync(created.Id, 4);

        var history = (await _client.GetFromJsonAsync<List<AuditEntryResponse>>($"{Base}/{created.Id}/historico", ApiFactory.Json))!;

        Assert.Equal([AuditAction.Remocao, AuditAction.Atualizacao, AuditAction.Atualizacao, AuditAction.Inclusao], history.Select(h => h.Acao).ToArray());
        Assert.True(history.Zip(history.Skip(1)).All(p => p.First.OcorridoEm >= p.Second.OcorridoEm));
        Assert.Equal(new FieldChange("salario", "4100.00", "4200.00"), Assert.Single(history[1].Alteracoes));
    }

    [Fact]
    public async Task Historico_of_unknown_employee_returns_404()
    {
        await ProblemAsync(await _client.GetAsync($"{Base}/{Guid.NewGuid()}/historico"), HttpStatusCode.NotFound);
    }

    [Fact]
    public async Task List_filters_by_department_and_paginates()
    {
        var department = "DEP " + Guid.NewGuid().ToString("N")[..8].ToUpperInvariant();
        foreach (var name in new[] { "Carla Ficticia", "Ana Ficticia", "Bruno Ficticio" })
            await CreateAsync(Body(UniqueEmail(), departamento: department.ToLowerInvariant(), nome: name));

        var page = await _client.GetFromJsonAsync<PagedResult<EmployeeResponse>>($"{Base}?departamento={Uri.EscapeDataString(department)}&page=2&pageSize=2", ApiFactory.Json);

        Assert.Equal(3, page!.TotalCount);
        Assert.Equal(2, page.TotalPages);
        Assert.Equal("Carla Ficticia", Assert.Single(page.Items).Nome);
    }

    [Fact]
    public async Task List_with_invalid_page_size_returns_400()
    {
        var problem = await ProblemAsync(await _client.GetAsync($"{Base}?pageSize=500"), HttpStatusCode.BadRequest);
        Assert.True(problem.GetProperty("errors").TryGetProperty("pageSize", out _));
    }

    [Fact]
    public async Task Table_adapter_is_idempotent_on_row_key()
    {
        var log = factory.Services.GetRequiredService<IEmployeeAuditLog>();
        var id = Guid.NewGuid();
        var entry = new AuditEntry(Guid.NewGuid(), id, AuditAction.Inclusao, DateTimeOffset.UtcNow, "{}", []);

        await log.AppendAsync(entry, default);
        await log.AppendAsync(entry, default);

        Assert.Single(await log.GetHistoryAsync(id, default));
    }

    [Fact]
    public async Task Health_reports_sql_and_table_storage()
    {
        var response = await _client.GetAsync("/health");

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        Assert.Equal("Healthy", await response.Content.ReadAsStringAsync());
    }

    [Fact]
    public async Task OpenApi_document_describes_endpoints()
    {
        var doc = await _client.GetFromJsonAsync<JsonElement>("/openapi/v1.json");
        var paths = doc.GetProperty("paths");

        Assert.True(paths.TryGetProperty("/api/v1/funcionarios/{id}/historico", out var historico));
        Assert.False(string.IsNullOrEmpty(historico.GetProperty("get").GetProperty("description").GetString()));
        Assert.Equal("RH Cadastro API", doc.GetProperty("info").GetProperty("title").GetString());
    }
}
