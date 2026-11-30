using AgendaTarefas.Application;
using AgendaTarefas.Domain;
using Microsoft.EntityFrameworkCore;

namespace AgendaTarefas.Infrastructure;

/// <summary>Repositório EF Core; consultas de listagem não rastreiam entidades.</summary>
internal sealed class TaskRepository(TasksDbContext db) : ITaskRepository
{
    public async Task AddAsync(TaskItem task, CancellationToken cancellationToken) =>
        await db.Tasks.AddAsync(task, cancellationToken);

    public Task<TaskItem?> FindAsync(Guid id, CancellationToken cancellationToken) =>
        db.Tasks.FirstOrDefaultAsync(t => t.Id == id, cancellationToken);

    public void Remove(TaskItem task) => db.Tasks.Remove(task);

    public async Task SaveChangesAsync(CancellationToken cancellationToken)
    {
        try
        {
            await db.SaveChangesAsync(cancellationToken);
        }
        catch (DbUpdateConcurrencyException ex)
        {
            throw new ConcurrencyConflictException(ex);
        }
    }

    public async Task<PagedResult<TaskItem>> SearchAsync(TaskSearchCriteria criteria, CancellationToken cancellationToken)
    {
        var query = db.Tasks.AsNoTracking();

        if (criteria.TitleContains is { } title)
            query = query.Where(t => t.Title.Contains(title));
        if (criteria.DueFromUtc is { } from)
            query = query.Where(t => t.DueAt >= from);
        if (criteria.DueToUtc is { } to)
            query = query.Where(t => t.DueAt < to);
        if (criteria.Status is { } status)
            query = query.Where(t => t.Status == status);

        var total = await query.CountAsync(cancellationToken);

        var ordered = (criteria.SortBy, criteria.Descending) switch
        {
            (TaskSortField.Title, false) => query.OrderBy(t => t.Title),
            (TaskSortField.Title, true) => query.OrderByDescending(t => t.Title),
            (TaskSortField.CreatedAt, false) => query.OrderBy(t => t.CreatedAt),
            (TaskSortField.CreatedAt, true) => query.OrderByDescending(t => t.CreatedAt),
            (_, false) => query.OrderBy(t => t.DueAt),
            (_, true) => query.OrderByDescending(t => t.DueAt)
        };

        var items = await ordered
            .ThenBy(t => t.Id)
            .Skip((criteria.Page - 1) * criteria.PageSize)
            .Take(criteria.PageSize)
            .ToListAsync(cancellationToken);

        return new PagedResult<TaskItem>(items, criteria.Page, criteria.PageSize, total);
    }
}
