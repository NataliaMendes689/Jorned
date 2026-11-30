using RhCadastro.Application;
using RhCadastro.Domain;

namespace RhCadastro.UnitTests;

internal static class Samples
{
    public static readonly DateTimeOffset Now = new(2026, 11, 30, 12, 0, 0, TimeSpan.Zero);

    public static EmployeeData Data(
        string? name = "Fulano Ficticio",
        string? email = "fulano.ficticio@example.com",
        string? department = "TI",
        decimal salary = 4500.50m,
        DateOnly? admission = null,
        string? extension = "1234",
        string? address = "Rua Exemplo, 100") =>
        new(name, address, extension, email, department, salary, admission ?? new DateOnly(2024, 3, 1));

    public static EmployeeRequest Request(
        string? nome = "Fulano Ficticio",
        string? email = "fulano.ficticio@example.com",
        string? departamento = "TI",
        decimal? salario = 4500.50m,
        DateOnly? admissao = null,
        string? ramal = "1234") =>
        new(nome, "Rua Exemplo, 100", ramal, email, departamento, salario, admissao ?? new DateOnly(2024, 3, 1));
}

/// <summary>Repositório, outbox e unidade de trabalho em memória.</summary>
internal sealed class InMemoryStore : IEmployeeRepository, IAuditOutbox, IUnitOfWork, IOutboxStore
{
    public List<Employee> Employees { get; } = [];
    public List<AuditOutboxMessage> Outbox { get; } = [];
    public List<AuditOutboxMessage> PendingOutbox { get; } = [];
    public int SaveCount { get; private set; }
    public byte[]? ExpectedVersion { get; private set; }

    private readonly List<Employee> _pendingAdds = [];
    private readonly List<Employee> _pendingRemoves = [];

    public void Add(Employee employee) => _pendingAdds.Add(employee);

    public void Remove(Employee employee) => _pendingRemoves.Add(employee);

    public Task<Employee?> FindAsync(Guid id, CancellationToken cancellationToken) =>
        Task.FromResult(Employees.FirstOrDefault(e => e.Id == id));

    public Task<PagedResult<Employee>> ListAsync(Department? department, int page, int pageSize, CancellationToken cancellationToken)
    {
        var query = Employees.Where(e => department is null || e.Department == department).OrderBy(e => e.Name).ToList();
        return Task.FromResult(new PagedResult<Employee>(query.Skip((page - 1) * pageSize).Take(pageSize).ToList(), page, pageSize, query.Count));
    }

    public void SetExpectedVersion(Employee employee, byte[] version) => ExpectedVersion = version;

    public void Enqueue(AuditOutboxMessage message) => PendingOutbox.Add(message);

    public Task SaveChangesAsync(CancellationToken cancellationToken)
    {
        Employees.AddRange(_pendingAdds);
        Employees.RemoveAll(_pendingRemoves.Contains);
        Outbox.AddRange(PendingOutbox);
        _pendingAdds.Clear();
        _pendingRemoves.Clear();
        PendingOutbox.Clear();
        SaveCount++;
        return Task.CompletedTask;
    }

    public Task<IReadOnlyList<AuditOutboxMessage>> GetDueAsync(DateTimeOffset now, int batchSize, CancellationToken cancellationToken) =>
        Task.FromResult<IReadOnlyList<AuditOutboxMessage>>(Outbox
            .Where(m => m.ProcessedAt is null && m.PoisonedAt is null && m.NextAttemptAt <= now)
            .OrderBy(m => m.OccurredAt)
            .Take(batchSize)
            .ToList());

    public Task SaveAsync(CancellationToken cancellationToken)
    {
        SaveCount++;
        return Task.CompletedTask;
    }
}

/// <summary>Log de auditoria em memória, indexado por RowKey, com falhas programáveis.</summary>
internal sealed class FakeAuditLog : IEmployeeAuditLog
{
    public Dictionary<string, AuditEntry> Rows { get; } = [];
    public int Calls { get; private set; }
    public Func<AuditEntry, bool> ShouldFail { get; set; } = _ => false;

    public Task AppendAsync(AuditEntry entry, CancellationToken cancellationToken)
    {
        Calls++;
        if (ShouldFail(entry))
            throw new InvalidOperationException("Table Storage indisponível.");

        Rows.TryAdd(entry.PartitionKey + "|" + entry.RowKey, entry);
        return Task.CompletedTask;
    }

    public Task<IReadOnlyList<AuditEntry>> GetHistoryAsync(Guid employeeId, CancellationToken cancellationToken) =>
        Task.FromResult<IReadOnlyList<AuditEntry>>(Rows.Values.Where(r => r.EmployeeId == employeeId).ToList());
}
