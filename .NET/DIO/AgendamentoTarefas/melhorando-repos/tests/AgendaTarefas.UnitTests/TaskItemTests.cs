using AgendaTarefas.Domain;

namespace AgendaTarefas.UnitTests;

public class TaskItemTests
{
    private static readonly DateTimeOffset Now = new(2026, 11, 30, 12, 0, 0, TimeSpan.Zero);
    private static readonly DateTimeOffset Due = new(2026, 12, 1, 9, 0, 0, TimeSpan.FromHours(-3));

    [Fact]
    public void Create_starts_pending_with_utc_dates_and_trimmed_text()
    {
        var task = TaskItem.Create("  Revisar relatório  ", "  Conferir totais ", Due, Now);

        Assert.NotEqual(Guid.Empty, task.Id);
        Assert.Equal("Revisar relatório", task.Title);
        Assert.Equal("Conferir totais", task.Description);
        Assert.Equal(TaskItemStatus.Pending, task.Status);
        Assert.Equal(TimeSpan.Zero, task.DueAt.Offset);
        Assert.Equal(new DateTimeOffset(2026, 12, 1, 12, 0, 0, TimeSpan.Zero), task.DueAt);
        Assert.Equal(Now, task.CreatedAt);
        Assert.Null(task.CompletedAt);
    }

    [Fact]
    public void Create_turns_blank_description_into_null()
    {
        var task = TaskItem.Create("Título", "   ", Due, Now);
        Assert.Null(task.Description);
    }

    [Theory]
    [InlineData("")]
    [InlineData("   ")]
    [InlineData(null)]
    public void Create_requires_title(string? title)
    {
        var ex = Assert.Throws<DomainException>(() => TaskItem.Create(title!, null, Due, Now));
        Assert.Equal(TaskErrors.TitleRequired, ex.Error);
    }

    [Fact]
    public void Create_rejects_title_longer_than_limit()
    {
        var ex = Assert.Throws<DomainException>(() => TaskItem.Create(new string('a', TaskItem.TitleMaxLength + 1), null, Due, Now));
        Assert.Equal(TaskErrors.TitleTooLong, ex.Error);
    }

    [Fact]
    public void Create_accepts_title_at_exact_limit()
    {
        var task = TaskItem.Create(new string('a', TaskItem.TitleMaxLength), null, Due, Now);
        Assert.Equal(TaskItem.TitleMaxLength, task.Title.Length);
    }

    [Fact]
    public void Create_rejects_description_longer_than_limit()
    {
        var ex = Assert.Throws<DomainException>(() => TaskItem.Create("Título", new string('d', TaskItem.DescriptionMaxLength + 1), Due, Now));
        Assert.Equal(TaskErrors.DescriptionTooLong, ex.Error);
    }

    [Fact]
    public void Create_requires_due_date()
    {
        var ex = Assert.Throws<DomainException>(() => TaskItem.Create("Título", null, default, Now));
        Assert.Equal(TaskErrors.DueDateRequired, ex.Error);
    }

    [Fact]
    public void Complete_sets_done_and_completion_instant()
    {
        var task = TaskItem.Create("Título", null, Due, Now);
        var later = Now.AddHours(2);

        task.Complete(later);

        Assert.Equal(TaskItemStatus.Done, task.Status);
        Assert.Equal(later, task.CompletedAt);
    }

    [Fact]
    public void Complete_twice_is_a_conflict()
    {
        var task = TaskItem.Create("Título", null, Due, Now);
        task.Complete(Now);

        var ex = Assert.Throws<DomainException>(() => task.Complete(Now));
        Assert.Equal(TaskErrors.AlreadyCompleted, ex.Error);
        Assert.Equal(DomainErrorKind.Conflict, ex.Error.Kind);
    }

    [Fact]
    public void Reopen_returns_to_pending_and_clears_completion()
    {
        var task = TaskItem.Create("Título", null, Due, Now);
        task.Complete(Now);

        task.Reopen();

        Assert.Equal(TaskItemStatus.Pending, task.Status);
        Assert.Null(task.CompletedAt);
    }

    [Fact]
    public void Reopen_pending_task_is_a_conflict()
    {
        var task = TaskItem.Create("Título", null, Due, Now);
        var ex = Assert.Throws<DomainException>(task.Reopen);
        Assert.Equal(TaskErrors.NotCompleted, ex.Error);
    }

    [Fact]
    public void UpdateDetails_keeps_status_and_validates()
    {
        var task = TaskItem.Create("Título", null, Due, Now);
        task.Complete(Now);

        task.UpdateDetails("Novo título", "Nova descrição", Due.AddDays(1));

        Assert.Equal("Novo título", task.Title);
        Assert.Equal(TaskItemStatus.Done, task.Status);
        Assert.Throws<DomainException>(() => task.UpdateDetails(" ", null, Due));
        Assert.Equal("Novo título", task.Title);
    }
}
