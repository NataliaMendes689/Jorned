using RhCadastro.Domain;

namespace RhCadastro.Application;

/// <summary>Página de resultados.</summary>
public sealed record PagedResult<T>(IReadOnlyList<T> Items, int Page, int PageSize, int TotalCount)
{
    public int TotalPages => TotalCount == 0 ? 0 : (int)Math.Ceiling(TotalCount / (double)PageSize);
}

/// <summary>Persistência do agregado funcionário.</summary>
public interface IEmployeeRepository
{
    void Add(Employee employee);

    void Remove(Employee employee);

    Task<Employee?> FindAsync(Guid id, CancellationToken cancellationToken);

    Task<PagedResult<Employee>> ListAsync(Department? department, int page, int pageSize, CancellationToken cancellationToken);

    /// <summary>Define a versão esperada para a checagem de concorrência otimista.</summary>
    void SetExpectedVersion(Employee employee, byte[] version);
}

/// <summary>Enfileira mensagens de auditoria na mesma unidade de trabalho da alteração.</summary>
public interface IAuditOutbox
{
    void Enqueue(AuditOutboxMessage message);
}

/// <summary>Confirma alterações e mensagens da outbox numa única transação.</summary>
public interface IUnitOfWork
{
    /// <exception cref="ConcurrencyConflictException">Quando a versão do registro mudou.</exception>
    Task SaveChangesAsync(CancellationToken cancellationToken);
}

/// <summary>Leitura e gravação das mensagens pendentes da outbox.</summary>
public interface IOutboxStore
{
    Task<IReadOnlyList<AuditOutboxMessage>> GetDueAsync(DateTimeOffset now, int batchSize, CancellationToken cancellationToken);

    Task SaveAsync(CancellationToken cancellationToken);
}

public sealed class EmployeeNotFoundException(Guid id) : Exception($"Funcionário '{id}' não encontrado.")
{
    public Guid Id { get; } = id;
}

public sealed class ConcurrencyConflictException(string message) : Exception(message);

public sealed class DuplicateEmailException() : Exception("Já existe um funcionário com este e-mail profissional.");

/// <summary>Erros de validação agrupados por campo.</summary>
public sealed class RequestValidationException(IReadOnlyDictionary<string, string[]> errors)
    : Exception("Um ou mais campos são inválidos.")
{
    public IReadOnlyDictionary<string, string[]> Errors { get; } = errors;
}
