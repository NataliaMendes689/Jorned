using AgendaTarefas.Domain;
using Microsoft.EntityFrameworkCore;

namespace AgendaTarefas.Infrastructure;

/// <summary>Contexto EF Core da agenda de tarefas.</summary>
public sealed class TasksDbContext(DbContextOptions<TasksDbContext> options) : DbContext(options)
{
    public DbSet<TaskItem> Tasks => Set<TaskItem>();

    protected override void OnModelCreating(ModelBuilder modelBuilder) =>
        modelBuilder.ApplyConfigurationsFromAssembly(typeof(TasksDbContext).Assembly);
}
