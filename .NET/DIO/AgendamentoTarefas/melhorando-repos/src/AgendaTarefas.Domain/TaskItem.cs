namespace AgendaTarefas.Domain;

/// <summary>Agregado tarefa. Datas são sempre armazenadas em UTC.</summary>
public sealed class TaskItem
{
    public const int TitleMaxLength = 120;
    public const int DescriptionMaxLength = 1000;

    private TaskItem()
    {
        Title = string.Empty;
    }

    public Guid Id { get; private set; }

    public string Title { get; private set; }

    public string? Description { get; private set; }

    public DateTimeOffset DueAt { get; private set; }

    public TaskItemStatus Status { get; private set; }

    public DateTimeOffset CreatedAt { get; private set; }

    public DateTimeOffset? CompletedAt { get; private set; }

    /// <summary>Token de concorrência otimista gerado pelo banco.</summary>
    public byte[] RowVersion { get; private set; } = [];

    /// <summary>Cria uma tarefa pendente.</summary>
    public static TaskItem Create(string title, string? description, DateTimeOffset dueAt, DateTimeOffset now)
    {
        var task = new TaskItem
        {
            Id = Guid.CreateVersion7(now),
            Status = TaskItemStatus.Pending,
            CreatedAt = now.ToUniversalTime()
        };
        task.ApplyDetails(title, description, dueAt);
        return task;
    }

    /// <summary>Altera título, descrição e data mantendo a situação atual.</summary>
    public void UpdateDetails(string title, string? description, DateTimeOffset dueAt) =>
        ApplyDetails(title, description, dueAt);

    /// <summary>Conclui a tarefa registrando o instante da conclusão.</summary>
    public void Complete(DateTimeOffset now)
    {
        if (Status == TaskItemStatus.Done)
            throw new DomainException(TaskErrors.AlreadyCompleted);

        Status = TaskItemStatus.Done;
        CompletedAt = now.ToUniversalTime();
    }

    /// <summary>Reabre uma tarefa concluída.</summary>
    public void Reopen()
    {
        if (Status != TaskItemStatus.Done)
            throw new DomainException(TaskErrors.NotCompleted);

        Status = TaskItemStatus.Pending;
        CompletedAt = null;
    }

    private void ApplyDetails(string title, string? description, DateTimeOffset dueAt)
    {
        var normalizedTitle = title?.Trim();
        if (string.IsNullOrEmpty(normalizedTitle))
            throw new DomainException(TaskErrors.TitleRequired);
        if (normalizedTitle.Length > TitleMaxLength)
            throw new DomainException(TaskErrors.TitleTooLong);

        var normalizedDescription = string.IsNullOrWhiteSpace(description) ? null : description.Trim();
        if (normalizedDescription?.Length > DescriptionMaxLength)
            throw new DomainException(TaskErrors.DescriptionTooLong);

        if (dueAt == default)
            throw new DomainException(TaskErrors.DueDateRequired);

        Title = normalizedTitle;
        Description = normalizedDescription;
        DueAt = dueAt.ToUniversalTime();
    }
}
