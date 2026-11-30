using AgendaTarefas.Domain;

namespace AgendaTarefas.Application;

/// <summary>Campos editáveis comuns à criação e à alteração.</summary>
public interface ITaskDetails
{
    string? Title { get; }

    string? Description { get; }

    DateTimeOffset? DueAt { get; }
}

/// <summary>Dados para criar uma tarefa.</summary>
/// <param name="Title">Título (obrigatório, até 120 caracteres).</param>
/// <param name="Description">Descrição opcional (até 1000 caracteres).</param>
/// <param name="DueAt">Data e hora com offset ISO 8601, por exemplo 2026-12-01T09:00:00-03:00.</param>
public sealed record CreateTaskRequest(string? Title, string? Description, DateTimeOffset? DueAt) : ITaskDetails;

/// <summary>Dados para alterar uma tarefa.</summary>
/// <param name="Title">Título (obrigatório, até 120 caracteres).</param>
/// <param name="Description">Descrição opcional (até 1000 caracteres).</param>
/// <param name="DueAt">Data e hora com offset ISO 8601.</param>
public sealed record UpdateTaskRequest(string? Title, string? Description, DateTimeOffset? DueAt) : ITaskDetails;

/// <summary>Filtros, ordenação e paginação da listagem.</summary>
/// <param name="Title">Trecho do título, sem diferenciar maiúsculas nem acentos.</param>
/// <param name="Date">Dia local no formato yyyy-MM-dd.</param>
/// <param name="Status">Pending ou Done.</param>
/// <param name="Page">Página a partir de 1 (padrão 1).</param>
/// <param name="PageSize">Itens por página, de 1 a 100 (padrão 20).</param>
/// <param name="SortBy">dueAt (padrão), title ou createdAt.</param>
/// <param name="SortDirection">asc (padrão) ou desc.</param>
public sealed record SearchTasksRequest(
    string? Title = null,
    string? Date = null,
    string? Status = null,
    int? Page = null,
    int? PageSize = null,
    string? SortBy = null,
    string? SortDirection = null);

/// <summary>Representação pública de uma tarefa.</summary>
public sealed record TaskItemDto(
    Guid Id,
    string Title,
    string? Description,
    DateTimeOffset DueAt,
    TaskItemStatus Status,
    DateTimeOffset CreatedAt,
    DateTimeOffset? CompletedAt,
    string Version)
{
    internal static TaskItemDto From(TaskItem task) => new(
        task.Id,
        task.Title,
        task.Description,
        task.DueAt,
        task.Status,
        task.CreatedAt,
        task.CompletedAt,
        Convert.ToBase64String(task.RowVersion));
}

/// <summary>Página de resultados.</summary>
public sealed record PagedResult<T>(IReadOnlyList<T> Items, int Page, int PageSize, int TotalCount)
{
    public int TotalPages => TotalCount == 0 ? 0 : (int)Math.Ceiling(TotalCount / (double)PageSize);
}

/// <summary>Campos disponíveis para ordenação.</summary>
public enum TaskSortField
{
    DueAt,
    Title,
    CreatedAt
}

/// <summary>Critérios normalizados entregues ao repositório. O intervalo de datas é semiaberto [início, fim).</summary>
public sealed record TaskSearchCriteria(
    string? TitleContains,
    DateTimeOffset? DueFromUtc,
    DateTimeOffset? DueToUtc,
    TaskItemStatus? Status,
    TaskSortField SortBy,
    bool Descending,
    int Page,
    int PageSize);

/// <summary>Persistência do agregado <see cref="TaskItem"/>.</summary>
public interface ITaskRepository
{
    Task AddAsync(TaskItem task, CancellationToken cancellationToken);

    Task<TaskItem?> FindAsync(Guid id, CancellationToken cancellationToken);

    void Remove(TaskItem task);

    /// <summary>Grava as alterações; lança <see cref="ConcurrencyConflictException"/> se a versão mudou no banco.</summary>
    Task SaveChangesAsync(CancellationToken cancellationToken);

    /// <summary>Consulta somente leitura.</summary>
    Task<PagedResult<TaskItem>> SearchAsync(TaskSearchCriteria criteria, CancellationToken cancellationToken);
}
