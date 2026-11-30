using AgendaTarefas.Domain;
using FluentValidation;

namespace AgendaTarefas.Application;

/// <summary>Casos de uso de tarefas.</summary>
public sealed class TaskService(
    ITaskRepository repository,
    TimeProvider clock,
    IValidator<CreateTaskRequest> createValidator,
    IValidator<UpdateTaskRequest> updateValidator,
    IValidator<SearchTasksRequest> searchValidator)
{
    public const int DefaultPageSize = 20;

    public async Task<TaskItemDto> CreateAsync(CreateTaskRequest request, CancellationToken cancellationToken = default)
    {
        await createValidator.ValidateAndThrowAsync(request, cancellationToken);
        var task = TaskItem.Create(request.Title!, request.Description, request.DueAt!.Value, clock.GetUtcNow());
        await repository.AddAsync(task, cancellationToken);
        await repository.SaveChangesAsync(cancellationToken);
        return TaskItemDto.From(task);
    }

    public async Task<TaskItemDto> GetAsync(Guid id, CancellationToken cancellationToken = default) =>
        TaskItemDto.From(await LoadAsync(id, null, cancellationToken));

    /// <param name="id">Identificador da tarefa.</param>
    /// <param name="request">Novos dados.</param>
    /// <param name="expectedVersion">Versão vinda de If-Match; nula ou "*" dispensa a verificação.</param>
    /// <param name="cancellationToken">Cancelamento.</param>
    public async Task<TaskItemDto> UpdateAsync(Guid id, UpdateTaskRequest request, string? expectedVersion, CancellationToken cancellationToken = default)
    {
        await updateValidator.ValidateAndThrowAsync(request, cancellationToken);
        var task = await LoadAsync(id, expectedVersion, cancellationToken);
        task.UpdateDetails(request.Title!, request.Description, request.DueAt!.Value);
        await repository.SaveChangesAsync(cancellationToken);
        return TaskItemDto.From(task);
    }

    public async Task<TaskItemDto> CompleteAsync(Guid id, string? expectedVersion, CancellationToken cancellationToken = default)
    {
        var task = await LoadAsync(id, expectedVersion, cancellationToken);
        task.Complete(clock.GetUtcNow());
        await repository.SaveChangesAsync(cancellationToken);
        return TaskItemDto.From(task);
    }

    public async Task<TaskItemDto> ReopenAsync(Guid id, string? expectedVersion, CancellationToken cancellationToken = default)
    {
        var task = await LoadAsync(id, expectedVersion, cancellationToken);
        task.Reopen();
        await repository.SaveChangesAsync(cancellationToken);
        return TaskItemDto.From(task);
    }

    public async Task DeleteAsync(Guid id, string? expectedVersion, CancellationToken cancellationToken = default)
    {
        var task = await LoadAsync(id, expectedVersion, cancellationToken);
        repository.Remove(task);
        await repository.SaveChangesAsync(cancellationToken);
    }

    public async Task<PagedResult<TaskItemDto>> SearchAsync(SearchTasksRequest request, CancellationToken cancellationToken = default)
    {
        await searchValidator.ValidateAndThrowAsync(request, cancellationToken);
        var criteria = BuildCriteria(request, clock.LocalTimeZone);
        var page = await repository.SearchAsync(criteria, cancellationToken);
        return new PagedResult<TaskItemDto>(page.Items.Select(TaskItemDto.From).ToList(), page.Page, page.PageSize, page.TotalCount);
    }

    /// <summary>Converte a requisição já validada em critérios, usando o fuso local para o filtro por dia.</summary>
    internal static TaskSearchCriteria BuildCriteria(SearchTasksRequest request, TimeZoneInfo localZone)
    {
        DateTimeOffset? from = null, to = null;
        if (request.Date is not null && SearchTasksValidator.TryParseDate(request.Date, out var day))
            (from, to) = LocalDay.ToUtcRange(day, localZone);

        TaskItemStatus? status = request.Status is not null && SearchTasksValidator.TryParseStatus(request.Status, out var parsed) ? parsed : null;
        var sortBy = request.SortBy is not null && SearchTasksValidator.TryParseSort(request.SortBy, out var field) ? field : TaskSortField.DueAt;
        var descending = string.Equals(request.SortDirection, "desc", StringComparison.OrdinalIgnoreCase);
        var title = string.IsNullOrWhiteSpace(request.Title) ? null : request.Title.Trim();

        return new TaskSearchCriteria(title, from, to, status, sortBy, descending, request.Page ?? 1, request.PageSize ?? DefaultPageSize);
    }

    private async Task<TaskItem> LoadAsync(Guid id, string? expectedVersion, CancellationToken cancellationToken)
    {
        var task = await repository.FindAsync(id, cancellationToken) ?? throw new TaskNotFoundException(id);
        if (expectedVersion is not null && expectedVersion != "*" && expectedVersion != Convert.ToBase64String(task.RowVersion))
            throw new PreconditionFailedException(id);
        return task;
    }
}
