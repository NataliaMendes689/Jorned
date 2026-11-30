using AgendaTarefas.Application;
using AgendaTarefas.Domain;

namespace AgendaTarefas.UnitTests;

/// <summary>Repositório em memória para testar os casos de uso sem banco.</summary>
internal sealed class InMemoryTaskRepository : ITaskRepository
{
    public List<TaskItem> Items { get; } = [];

    public int SaveCount { get; private set; }

    public TaskSearchCriteria? LastCriteria { get; private set; }

    public Task AddAsync(TaskItem task, CancellationToken cancellationToken)
    {
        Items.Add(task);
        return Task.CompletedTask;
    }

    public Task<TaskItem?> FindAsync(Guid id, CancellationToken cancellationToken) =>
        Task.FromResult(Items.FirstOrDefault(t => t.Id == id));

    public void Remove(TaskItem task) => Items.Remove(task);

    public Task SaveChangesAsync(CancellationToken cancellationToken)
    {
        SaveCount++;
        return Task.CompletedTask;
    }

    public Task<PagedResult<TaskItem>> SearchAsync(TaskSearchCriteria criteria, CancellationToken cancellationToken)
    {
        LastCriteria = criteria;
        var query = Items.AsEnumerable();
        if (criteria.TitleContains is { } title)
            query = query.Where(t => t.Title.Contains(title, StringComparison.OrdinalIgnoreCase));
        if (criteria.Status is { } status)
            query = query.Where(t => t.Status == status);
        var list = query.OrderBy(t => t.DueAt).ToList();
        var page = list.Skip((criteria.Page - 1) * criteria.PageSize).Take(criteria.PageSize).ToList();
        return Task.FromResult(new PagedResult<TaskItem>(page, criteria.Page, criteria.PageSize, list.Count));
    }
}
