using System.Text.Json;
using Microsoft.Extensions.Time.Testing;
using RhCadastro.Application;
using RhCadastro.Domain;

namespace RhCadastro.UnitTests;

public sealed class EmployeeServiceTests
{
    private readonly FakeTimeProvider _clock = new(Samples.Now);
    private readonly InMemoryStore _store = new();
    private readonly FakeAuditLog _log = new();
    private readonly EmployeeService _service;

    public EmployeeServiceTests() => _service = new EmployeeService(_store, _store, _store, _log, _clock);

    [Fact]
    public async Task Create_persists_and_enqueues_exactly_one_inclusion()
    {
        var created = await _service.CreateAsync(Samples.Request(), default);

        Assert.Single(_store.Employees);
        var message = Assert.Single(_store.Outbox);
        Assert.Equal(AuditAction.Inclusao, message.Action);
        Assert.Equal(created.Id, message.EmployeeId);
        Assert.Equal(1, _store.SaveCount);
        Assert.Equal("fulano.ficticio@example.com", JsonDocument.Parse(message.Snapshot).RootElement.GetProperty("email").GetString());
    }

    [Fact]
    public async Task Create_with_invalid_data_saves_nothing()
    {
        var ex = await Assert.ThrowsAsync<RequestValidationException>(() => _service.CreateAsync(Samples.Request(email: "invalido"), default));

        Assert.Contains("emailProfissional", ex.Errors.Keys);
        Assert.Empty(_store.Outbox);
        Assert.Equal(0, _store.SaveCount);
    }

    [Fact]
    public async Task Missing_required_fields_are_reported_with_domain_errors()
    {
        var request = new EmployeeRequest("", null, null, "x", "TI", null, null);

        var ex = await Assert.ThrowsAsync<RequestValidationException>(() => _service.CreateAsync(request, default));

        Assert.Equal(["dataAdmissao", "emailProfissional", "nome", "salario"], ex.Errors.Keys.Order().ToArray());
    }

    [Fact]
    public async Task Get_unknown_throws_not_found()
    {
        await Assert.ThrowsAsync<EmployeeNotFoundException>(() => _service.GetAsync(Guid.NewGuid(), default));
    }

    [Fact]
    public async Task Update_enqueues_update_with_diff()
    {
        var created = await _service.CreateAsync(Samples.Request(), default);

        await _service.UpdateAsync(created.Id, Samples.Request(ramal: "9876"), null, default);

        var message = _store.Outbox[^1];
        Assert.Equal(AuditAction.Atualizacao, message.Action);
        Assert.Equal([new FieldChange("ramal", "1234", "9876")], message.ToEntry().Changes);
    }

    [Fact]
    public async Task Update_without_changes_does_not_audit()
    {
        var created = await _service.CreateAsync(Samples.Request(), default);

        await _service.UpdateAsync(created.Id, Samples.Request(), null, default);

        Assert.Single(_store.Outbox);
        Assert.Equal(1, _store.SaveCount);
    }

    [Fact]
    public async Task Update_forwards_expected_version()
    {
        var created = await _service.CreateAsync(Samples.Request(), default);

        await _service.UpdateAsync(created.Id, Samples.Request(nome: "Beltrano Ficticio"), [1, 2, 3], default);

        Assert.Equal([1, 2, 3], _store.ExpectedVersion);
    }

    [Fact]
    public async Task Update_unknown_throws_not_found()
    {
        await Assert.ThrowsAsync<EmployeeNotFoundException>(() => _service.UpdateAsync(Guid.NewGuid(), Samples.Request(), null, default));
    }

    [Fact]
    public async Task Delete_removes_and_enqueues_removal()
    {
        var created = await _service.CreateAsync(Samples.Request(), default);

        await _service.DeleteAsync(created.Id, null, default);

        Assert.Empty(_store.Employees);
        Assert.Equal([AuditAction.Inclusao, AuditAction.Remocao], _store.Outbox.Select(m => m.Action).ToArray());
    }

    [Fact]
    public async Task Delete_unknown_throws_not_found()
    {
        await Assert.ThrowsAsync<EmployeeNotFoundException>(() => _service.DeleteAsync(Guid.NewGuid(), null, default));
        Assert.Empty(_store.Outbox);
    }

    [Theory]
    [InlineData(0, 10, "page")]
    [InlineData(1, 0, "pageSize")]
    [InlineData(1, 101, "pageSize")]
    public async Task List_validates_paging(int page, int pageSize, string field)
    {
        var ex = await Assert.ThrowsAsync<RequestValidationException>(() => _service.ListAsync(null, page, pageSize, default));
        Assert.Contains(field, ex.Errors.Keys);
    }

    [Fact]
    public async Task List_filters_by_normalized_department()
    {
        await _service.CreateAsync(Samples.Request(email: "a@example.com", departamento: "Financeiro"), default);
        await _service.CreateAsync(Samples.Request(email: "b@example.com", departamento: "TI"), default);

        var result = await _service.ListAsync("  financeiro ", 1, 10, default);

        Assert.Equal("FINANCEIRO", Assert.Single(result.Items).Departamento);
        Assert.Equal(1, result.TotalPages);
    }

    [Fact]
    public async Task History_is_returned_newest_first_even_after_removal()
    {
        var created = await _service.CreateAsync(Samples.Request(), default);
        _clock.Advance(TimeSpan.FromMinutes(1));
        await _service.UpdateAsync(created.Id, Samples.Request(salario: 9000m), null, default);
        _clock.Advance(TimeSpan.FromMinutes(1));
        await _service.DeleteAsync(created.Id, null, default);
        foreach (var message in _store.Outbox)
            await _log.AppendAsync(message.ToEntry(), default);

        var history = await _service.HistoryAsync(created.Id, default);

        Assert.Equal([AuditAction.Remocao, AuditAction.Atualizacao, AuditAction.Inclusao], history.Select(h => h.Acao).ToArray());
    }

    [Fact]
    public async Task History_of_unknown_employee_throws_not_found()
    {
        await Assert.ThrowsAsync<EmployeeNotFoundException>(() => _service.HistoryAsync(Guid.NewGuid(), default));
    }
}
