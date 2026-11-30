using System.Net;
using System.Net.Http.Headers;
using System.Net.Http.Json;
using System.Text;
using System.Text.Json;
using AgendaTarefas.Application;
using AgendaTarefas.Domain;
using Microsoft.Extensions.DependencyInjection;

namespace AgendaTarefas.IntegrationTests;

[Collection(ApiCollection.Name)]
public sealed class TasksApiTests(ApiFactory factory) : IAsyncLifetime
{
    private const string Base = "/api/v1/tarefas";
    private static readonly DateTimeOffset Due = new(2026, 12, 1, 9, 0, 0, TimeSpan.FromHours(-3));

    private readonly HttpClient _client = factory.CreateClient();

    public Task InitializeAsync() => factory.ResetAsync();

    public Task DisposeAsync() => Task.CompletedTask;

    [Fact]
    public async Task Post_creates_task_with_location_and_etag()
    {
        var response = await _client.PostAsJsonAsync(Base, new { title = "Revisar relatório", description = "Conferir totais", dueAt = Due });

        Assert.Equal(HttpStatusCode.Created, response.StatusCode);
        var task = await ReadAsync<TaskItemDto>(response);
        Assert.Equal($"{Base}/{task.Id}", response.Headers.Location!.OriginalString);
        Assert.Equal($"\"{task.Version}\"", response.Headers.ETag!.Tag);
        Assert.Equal(TaskItemStatus.Pending, task.Status);
        Assert.Equal(factory.Clock.GetUtcNow(), task.CreatedAt);
        Assert.Equal(Due, task.DueAt);
        Assert.Contains("\"status\":\"Pending\"", await response.Content.ReadAsStringAsync());
    }

    [Fact]
    public async Task Post_invalid_returns_rfc9457_validation_problem()
    {
        var response = await _client.PostAsJsonAsync(Base, new { title = " ", description = new string('x', 1001) });

        var problem = await ReadProblemAsync(response, HttpStatusCode.BadRequest);
        Assert.Equal("Um ou mais campos são inválidos.", problem.GetProperty("title").GetString());
        Assert.Equal(400, problem.GetProperty("status").GetInt32());
        Assert.True(problem.TryGetProperty("traceId", out _));
        var errors = problem.GetProperty("errors");
        Assert.Equal("O título é obrigatório.", errors.GetProperty("title")[0].GetString());
        Assert.True(errors.TryGetProperty("description", out _));
        Assert.Equal("A data da tarefa é obrigatória.", errors.GetProperty("dueAt")[0].GetString());
    }

    [Fact]
    public async Task Post_malformed_json_returns_problem()
    {
        using var content = new StringContent("{\"title\": ", Encoding.UTF8, "application/json");
        var response = await _client.PostAsync(Base, content);

        await ReadProblemAsync(response, HttpStatusCode.BadRequest);
    }

    [Fact]
    public async Task Get_by_id_returns_task_and_etag()
    {
        var created = await CreateAsync("Comprar pão", Due);

        var response = await _client.GetAsync($"{Base}/{created.Id}");

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        Assert.Equal($"\"{created.Version}\"", response.Headers.ETag!.Tag);
        Assert.Equal("Comprar pão", (await ReadAsync<TaskItemDto>(response)).Title);
    }

    [Fact]
    public async Task Get_unknown_returns_not_found_problem()
    {
        var response = await _client.GetAsync($"{Base}/{Guid.NewGuid()}");

        var problem = await ReadProblemAsync(response, HttpStatusCode.NotFound);
        Assert.Equal("Tarefa não encontrada.", problem.GetProperty("title").GetString());
    }

    [Fact]
    public async Task Put_updates_and_changes_version()
    {
        var created = await CreateAsync("Título antigo", Due);

        var response = await SendAsync(HttpMethod.Put, $"{Base}/{created.Id}", created.Version, new { title = "Título novo", dueAt = Due.AddDays(1) });

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        var updated = await ReadAsync<TaskItemDto>(response);
        Assert.Equal("Título novo", updated.Title);
        Assert.Equal(Due.AddDays(1), updated.DueAt);
        Assert.NotEqual(created.Version, updated.Version);
    }

    [Fact]
    public async Task Put_with_stale_if_match_returns_412()
    {
        var created = await CreateAsync("Título", Due);
        await SendAsync(HttpMethod.Put, $"{Base}/{created.Id}", created.Version, new { title = "Primeira alteração", dueAt = Due });

        var response = await SendAsync(HttpMethod.Put, $"{Base}/{created.Id}", created.Version, new { title = "Segunda alteração", dueAt = Due });

        await ReadProblemAsync(response, HttpStatusCode.PreconditionFailed);
        Assert.Equal("Primeira alteração", (await GetAsync(created.Id)).Title);
    }

    [Fact]
    public async Task Put_unknown_returns_404()
    {
        var response = await _client.PutAsJsonAsync($"{Base}/{Guid.NewGuid()}", new { title = "x", dueAt = Due });
        await ReadProblemAsync(response, HttpStatusCode.NotFound);
    }

    [Fact]
    public async Task Put_without_due_date_returns_400()
    {
        var created = await CreateAsync("Título", Due);

        var response = await _client.PutAsJsonAsync($"{Base}/{created.Id}", new { title = "Título" });

        var problem = await ReadProblemAsync(response, HttpStatusCode.BadRequest);
        Assert.True(problem.GetProperty("errors").TryGetProperty("dueAt", out _));
    }

    [Fact]
    public async Task Complete_sets_done_with_clock_instant()
    {
        var created = await CreateAsync("Título", Due);
        factory.Clock.Advance(TimeSpan.FromHours(3));
        var expectedCompletion = factory.Clock.GetUtcNow();

        var response = await _client.PostAsync($"{Base}/{created.Id}/concluir", null);

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        var done = await ReadAsync<TaskItemDto>(response);
        Assert.Equal(TaskItemStatus.Done, done.Status);
        Assert.Equal(expectedCompletion, done.CompletedAt);
    }

    [Fact]
    public async Task Complete_twice_returns_409_with_code()
    {
        var created = await CreateAsync("Título", Due);
        await _client.PostAsync($"{Base}/{created.Id}/concluir", null);

        var response = await _client.PostAsync($"{Base}/{created.Id}/concluir", null);

        var problem = await ReadProblemAsync(response, HttpStatusCode.Conflict);
        Assert.Equal("task.already_completed", problem.GetProperty("code").GetString());
    }

    [Fact]
    public async Task Reopen_completed_task_returns_pending()
    {
        var created = await CreateAsync("Título", Due);
        await _client.PostAsync($"{Base}/{created.Id}/concluir", null);

        var response = await _client.PostAsync($"{Base}/{created.Id}/reabrir", null);

        var reopened = await ReadAsync<TaskItemDto>(response);
        Assert.Equal(TaskItemStatus.Pending, reopened.Status);
        Assert.Null(reopened.CompletedAt);
    }

    [Fact]
    public async Task Reopen_pending_task_returns_409()
    {
        var created = await CreateAsync("Título", Due);
        var response = await _client.PostAsync($"{Base}/{created.Id}/reabrir", null);
        var problem = await ReadProblemAsync(response, HttpStatusCode.Conflict);
        Assert.Equal("task.not_completed", problem.GetProperty("code").GetString());
    }

    [Fact]
    public async Task Delete_returns_204_and_task_disappears()
    {
        var created = await CreateAsync("Título", Due);

        var response = await _client.DeleteAsync($"{Base}/{created.Id}");

        Assert.Equal(HttpStatusCode.NoContent, response.StatusCode);
        Assert.Equal(HttpStatusCode.NotFound, (await _client.GetAsync($"{Base}/{created.Id}")).StatusCode);
    }

    [Fact]
    public async Task Delete_unknown_returns_404()
    {
        var response = await _client.DeleteAsync($"{Base}/{Guid.NewGuid()}");
        await ReadProblemAsync(response, HttpStatusCode.NotFound);
    }

    [Fact]
    public async Task List_filters_title_ignoring_case_and_accents()
    {
        await CreateAsync("Revisar Relatório anual", Due);
        await CreateAsync("relatorio mensal", Due);
        await CreateAsync("Academia", Due);

        var page = await ListAsync("?title=RELATORIO");

        Assert.Equal(2, page.TotalCount);
        Assert.DoesNotContain(page.Items, t => t.Title == "Academia");
    }

    [Fact]
    public async Task List_filters_by_local_day_boundaries()
    {
        var utc = TimeSpan.Zero;
        await CreateAsync("antes", new DateTimeOffset(2026, 12, 1, 2, 59, 59, utc));
        await CreateAsync("inicio", new DateTimeOffset(2026, 12, 1, 3, 0, 0, utc));
        await CreateAsync("fim", new DateTimeOffset(2026, 12, 2, 2, 59, 59, utc));
        await CreateAsync("depois", new DateTimeOffset(2026, 12, 2, 3, 0, 0, utc));

        var page = await ListAsync("?date=2026-12-01");

        Assert.Equal(["inicio", "fim"], page.Items.Select(t => t.Title).ToArray());
    }

    [Fact]
    public async Task List_filters_by_status()
    {
        var done = await CreateAsync("feita", Due);
        await CreateAsync("pendente", Due);
        await _client.PostAsync($"{Base}/{done.Id}/concluir", null);

        var page = await ListAsync("?status=Done");

        Assert.Equal("feita", Assert.Single(page.Items).Title);
    }

    [Fact]
    public async Task List_paginates_with_totals()
    {
        for (var i = 0; i < 5; i++)
            await CreateAsync($"Tarefa {i}", Due.AddHours(i));

        var page = await ListAsync("?page=3&pageSize=2");

        Assert.Equal("Tarefa 4", Assert.Single(page.Items).Title);
        Assert.Equal(5, page.TotalCount);
        Assert.Equal(3, page.TotalPages);
        Assert.Equal(3, page.Page);
    }

    [Fact]
    public async Task List_sorts_by_title_descending()
    {
        await CreateAsync("Banana", Due);
        await CreateAsync("Abacaxi", Due.AddHours(1));
        await CreateAsync("Caju", Due.AddHours(2));

        var page = await ListAsync("?sortBy=title&sortDirection=desc");

        Assert.Equal(["Caju", "Banana", "Abacaxi"], page.Items.Select(t => t.Title).ToArray());
    }

    [Fact]
    public async Task List_with_invalid_query_returns_validation_problem()
    {
        var response = await _client.GetAsync($"{Base}?pageSize=500&date=31-12-2026");

        var errors = (await ReadProblemAsync(response, HttpStatusCode.BadRequest)).GetProperty("errors");
        Assert.True(errors.TryGetProperty("pageSize", out _));
        Assert.True(errors.TryGetProperty("date", out _));
    }

    [Fact]
    public async Task Concurrent_save_with_outdated_rowversion_raises_conflict()
    {
        var created = await CreateAsync("Título", Due);
        await using var first = factory.Services.CreateAsyncScope();
        await using var second = factory.Services.CreateAsyncScope();
        var repoA = first.ServiceProvider.GetRequiredService<ITaskRepository>();
        var repoB = second.ServiceProvider.GetRequiredService<ITaskRepository>();
        var copyA = (await repoA.FindAsync(created.Id, default))!;
        var copyB = (await repoB.FindAsync(created.Id, default))!;

        copyA.UpdateDetails("Alteração A", null, Due);
        await repoA.SaveChangesAsync(default);
        copyB.UpdateDetails("Alteração B", null, Due);

        await Assert.ThrowsAsync<ConcurrencyConflictException>(() => repoB.SaveChangesAsync(default));
        Assert.Equal("Alteração A", (await GetAsync(created.Id)).Title);
    }

    [Fact]
    public async Task Health_reports_healthy_database()
    {
        var response = await _client.GetAsync("/health");

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        Assert.Equal("Healthy", await response.Content.ReadAsStringAsync());
    }

    [Fact]
    public async Task OpenApi_document_describes_versioned_routes()
    {
        var json = await _client.GetStringAsync("/openapi/v1.json");

        using var doc = JsonDocument.Parse(json);
        var paths = doc.RootElement.GetProperty("paths");
        Assert.True(paths.TryGetProperty("/api/v1/tarefas", out _));
        Assert.True(paths.TryGetProperty("/api/v1/tarefas/{id}/concluir", out _));
        Assert.Equal("Agenda de Tarefas API", doc.RootElement.GetProperty("info").GetProperty("title").GetString());
    }

    private async Task<TaskItemDto> CreateAsync(string title, DateTimeOffset dueAt)
    {
        var response = await _client.PostAsJsonAsync(Base, new { title, dueAt });
        Assert.Equal(HttpStatusCode.Created, response.StatusCode);
        return await ReadAsync<TaskItemDto>(response);
    }

    private async Task<TaskItemDto> GetAsync(Guid id) =>
        await ReadAsync<TaskItemDto>(await _client.GetAsync($"{Base}/{id}"));

    private async Task<PagedResult<TaskItemDto>> ListAsync(string query)
    {
        var response = await _client.GetAsync(Base + query);
        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        return await ReadAsync<PagedResult<TaskItemDto>>(response);
    }

    private Task<HttpResponseMessage> SendAsync(HttpMethod method, string url, string version, object body)
    {
        var request = new HttpRequestMessage(method, url) { Content = JsonContent.Create(body) };
        request.Headers.IfMatch.Add(new EntityTagHeaderValue($"\"{version}\""));
        return _client.SendAsync(request);
    }

    private static async Task<T> ReadAsync<T>(HttpResponseMessage response) =>
        (await response.Content.ReadFromJsonAsync<T>(ApiFactory.Json))!;

    private static async Task<JsonElement> ReadProblemAsync(HttpResponseMessage response, HttpStatusCode expected)
    {
        Assert.Equal(expected, response.StatusCode);
        Assert.Equal("application/problem+json", response.Content.Headers.ContentType?.MediaType);
        using var doc = JsonDocument.Parse(await response.Content.ReadAsStringAsync());
        return doc.RootElement.Clone();
    }
}
