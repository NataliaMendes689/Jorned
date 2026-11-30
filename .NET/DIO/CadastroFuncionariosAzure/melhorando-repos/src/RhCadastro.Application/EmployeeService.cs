using RhCadastro.Domain;

namespace RhCadastro.Application;

/// <summary>Corpo de criação e atualização (mesmos nomes do schema oficial).</summary>
public sealed record EmployeeRequest(
    string? Nome,
    string? Endereco,
    string? Ramal,
    string? EmailProfissional,
    string? Departamento,
    decimal? Salario,
    DateOnly? DataAdmissao);

/// <summary>Representação de saída do funcionário.</summary>
public sealed record EmployeeResponse(
    Guid Id,
    string Nome,
    string? Endereco,
    string? Ramal,
    string EmailProfissional,
    string Departamento,
    decimal Salario,
    DateOnly DataAdmissao,
    DateTimeOffset CriadoEm,
    DateTimeOffset AtualizadoEm,
    string Versao)
{
    public static EmployeeResponse From(Employee e) => new(
        e.Id, e.Name, e.Address, e.Extension, e.Email.Value, e.Department.Value, e.Salary, e.AdmissionDate,
        e.CreatedAt, e.UpdatedAt, Convert.ToBase64String(e.RowVersion));
}

/// <summary>Item do histórico de auditoria.</summary>
public sealed record AuditEntryResponse(
    Guid Id,
    AuditAction Acao,
    DateTimeOffset OcorridoEm,
    string Snapshot,
    IReadOnlyList<FieldChange> Alteracoes);

/// <summary>Casos de uso do cadastro; cada alteração enfileira exatamente uma entrada de auditoria.</summary>
public sealed class EmployeeService(
    IEmployeeRepository repository,
    IAuditOutbox outbox,
    IUnitOfWork unitOfWork,
    IEmployeeAuditLog auditLog,
    TimeProvider clock)
{
    public const int MaxPageSize = 100;

    public async Task<EmployeeResponse> CreateAsync(EmployeeRequest request, CancellationToken cancellationToken)
    {
        var employee = Guard(() => Employee.Create(ToData(request), clock));
        repository.Add(employee);
        outbox.Enqueue(AuditOutboxMessage.Create(employee.ToSnapshot(), AuditAction.Inclusao, [], clock.GetUtcNow()));
        await unitOfWork.SaveChangesAsync(cancellationToken);
        return EmployeeResponse.From(employee);
    }

    public async Task<EmployeeResponse> GetAsync(Guid id, CancellationToken cancellationToken) =>
        EmployeeResponse.From(await LoadAsync(id, cancellationToken));

    public async Task<EmployeeResponse> UpdateAsync(Guid id, EmployeeRequest request, byte[]? expectedVersion, CancellationToken cancellationToken)
    {
        var employee = await LoadAsync(id, cancellationToken);
        if (expectedVersion is not null)
            repository.SetExpectedVersion(employee, expectedVersion);

        var changes = Guard(() => employee.Update(ToData(request), clock));
        if (changes.Count == 0)
            return EmployeeResponse.From(employee);

        outbox.Enqueue(AuditOutboxMessage.Create(employee.ToSnapshot(), AuditAction.Atualizacao, changes, clock.GetUtcNow()));
        await unitOfWork.SaveChangesAsync(cancellationToken);
        return EmployeeResponse.From(employee);
    }

    public async Task DeleteAsync(Guid id, byte[]? expectedVersion, CancellationToken cancellationToken)
    {
        var employee = await LoadAsync(id, cancellationToken);
        if (expectedVersion is not null)
            repository.SetExpectedVersion(employee, expectedVersion);

        repository.Remove(employee);
        outbox.Enqueue(AuditOutboxMessage.Create(employee.ToSnapshot(), AuditAction.Remocao, [], clock.GetUtcNow()));
        await unitOfWork.SaveChangesAsync(cancellationToken);
    }

    public async Task<PagedResult<EmployeeResponse>> ListAsync(string? department, int page, int pageSize, CancellationToken cancellationToken)
    {
        var errors = new Dictionary<string, string[]>();
        if (page < 1)
            errors["page"] = ["A página deve ser maior ou igual a 1."];
        if (pageSize is < 1 or > MaxPageSize)
            errors["pageSize"] = [$"O tamanho da página deve estar entre 1 e {MaxPageSize}."];

        Department? filter = null;
        if (!string.IsNullOrWhiteSpace(department))
        {
            try
            {
                filter = Department.Create(department);
            }
            catch (DomainException ex)
            {
                errors["departamento"] = ex.Errors.Select(e => e.Message).ToArray();
            }
        }

        if (errors.Count > 0)
            throw new RequestValidationException(errors);

        var result = await repository.ListAsync(filter, page, pageSize, cancellationToken);
        return new PagedResult<EmployeeResponse>(result.Items.Select(EmployeeResponse.From).ToList(), result.Page, result.PageSize, result.TotalCount);
    }

    /// <summary>Histórico lido do log; funciona também para funcionários já removidos.</summary>
    public async Task<IReadOnlyList<AuditEntryResponse>> HistoryAsync(Guid id, CancellationToken cancellationToken)
    {
        var entries = await auditLog.GetHistoryAsync(id, cancellationToken);
        if (entries.Count == 0 && await repository.FindAsync(id, cancellationToken) is null)
            throw new EmployeeNotFoundException(id);

        return entries
            .OrderBy(e => e.RowKey, StringComparer.Ordinal)
            .Select(e => new AuditEntryResponse(e.EntryId, e.Action, e.OccurredAt, e.SnapshotJson, e.Changes))
            .ToList();
    }

    private async Task<Employee> LoadAsync(Guid id, CancellationToken cancellationToken) =>
        await repository.FindAsync(id, cancellationToken) ?? throw new EmployeeNotFoundException(id);

    private static EmployeeData ToData(EmployeeRequest request)
    {
        var errors = new Dictionary<string, string[]>();
        if (request.Salario is null)
            errors["salario"] = ["O salário é obrigatório."];
        if (request.DataAdmissao is null)
            errors["dataAdmissao"] = ["A data de admissão é obrigatória."];

        if (errors.Count > 0)
        {
            // Complementa com os demais erros do domínio para devolver tudo de uma vez.
            try
            {
                Employee.Create(new EmployeeData(request.Nome, request.Endereco, request.Ramal, request.EmailProfissional,
                    request.Departamento, 1m, DateOnly.MinValue), TimeProvider.System);
            }
            catch (DomainException ex)
            {
                foreach (var group in ex.Errors.GroupBy(e => e.Field))
                    errors[group.Key] = group.Select(e => e.Message).ToArray();
            }

            throw new RequestValidationException(errors);
        }

        return new EmployeeData(request.Nome, request.Endereco, request.Ramal, request.EmailProfissional,
            request.Departamento, request.Salario!.Value, request.DataAdmissao!.Value);
    }

    private static T Guard<T>(Func<T> action)
    {
        try
        {
            return action();
        }
        catch (DomainException ex)
        {
            throw new RequestValidationException(ex.Errors
                .GroupBy(e => e.Field)
                .ToDictionary(g => g.Key, g => g.Select(e => e.Message).ToArray()));
        }
    }
}
