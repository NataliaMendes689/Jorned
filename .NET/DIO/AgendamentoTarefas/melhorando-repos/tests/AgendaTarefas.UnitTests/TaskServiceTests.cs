using AgendaTarefas.Application;
using AgendaTarefas.Domain;
using FluentValidation;
using Microsoft.Extensions.Time.Testing;

namespace AgendaTarefas.UnitTests;

public class TaskServiceTests
{
    private static readonly DateTimeOffset Due = new(2026, 12, 1, 9, 0, 0, TimeSpan.FromHours(-3));

    private readonly InMemoryTaskRepository _repository = new();
    private readonly FakeTimeProvider _clock = new(new DateTimeOffset(2026, 11, 30, 12, 0, 0, TimeSpan.Zero));
    private readonly TaskService _service;

    public TaskServiceTests()
    {
        _clock.SetLocalTimeZone(TimeZoneInfo.FindSystemTimeZoneById("America/Sao_Paulo"));
        _service = new TaskService(
            _repository,
            _clock,
            new TaskDetailsValidator<CreateTaskRequest>(),
            new TaskDetailsValidator<UpdateTaskRequest>(),
            new SearchTasksValidator());
    }

    [Fact]
    public async Task Create_persists_and_uses_clock_for_created_at()
    {
        var dto = await _service.CreateAsync(new CreateTaskRequest("Pagar contas", null, Due));

        Assert.Single(_repository.Items);
        Assert.Equal(1, _repository.SaveCount);
        Assert.Equal(_clock.GetUtcNow(), dto.CreatedAt);
        Assert.Equal(TaskItemStatus.Pending, dto.Status);
    }

    [Fact]
    public async Task Create_with_invalid_data_reports_every_field_and_saves_nothing()
    {
        var ex = await Assert.ThrowsAsync<ValidationException>(() =>
            _service.CreateAsync(new CreateTaskRequest("", new string('x', 1001), null)));

        Assert.Equal(["Title", "Description", "DueAt"], ex.Errors.Select(e => e.PropertyName).ToArray());
        Assert.Empty(_repository.Items);
        Assert.Equal(0, _repository.SaveCount);
    }

    [Fact]
    public async Task Get_unknown_id_throws_not_found()
    {
        var id = Guid.NewGuid();
        var ex = await Assert.ThrowsAsync<TaskNotFoundException>(() => _service.GetAsync(id));
        Assert.Equal(id, ex.TaskId);
    }

    [Fact]
    public async Task Update_with_stale_version_throws_precondition_failed()
    {
        var created = await _service.CreateAsync(new CreateTaskRequest("Título", null, Due));

        await Assert.ThrowsAsync<PreconditionFailedException>(() =>
            _service.UpdateAsync(created.Id, new UpdateTaskRequest("Outro", null, Due), "versao-antiga"));
    }

    [Fact]
    public async Task Update_with_wildcard_version_is_accepted()
    {
        var created = await _service.CreateAsync(new CreateTaskRequest("Título", null, Due));

        var updated = await _service.UpdateAsync(created.Id, new UpdateTaskRequest("Outro", null, Due), "*");

        Assert.Equal("Outro", updated.Title);
    }

    [Fact]
    public async Task Complete_uses_clock_and_reopen_clears_it()
    {
        var created = await _service.CreateAsync(new CreateTaskRequest("Título", null, Due));
        _clock.Advance(TimeSpan.FromMinutes(30));

        var done = await _service.CompleteAsync(created.Id, null);
        Assert.Equal(_clock.GetUtcNow(), done.CompletedAt);

        var reopened = await _service.ReopenAsync(created.Id, null);
        Assert.Null(reopened.CompletedAt);
        Assert.Equal(TaskItemStatus.Pending, reopened.Status);
    }

    [Fact]
    public async Task Delete_removes_task()
    {
        var created = await _service.CreateAsync(new CreateTaskRequest("Título", null, Due));

        await _service.DeleteAsync(created.Id, null);

        Assert.Empty(_repository.Items);
    }

    [Fact]
    public async Task Search_converts_local_day_to_utc_range_with_clock_time_zone()
    {
        await _service.SearchAsync(new SearchTasksRequest(Date: "2026-12-01"));

        var criteria = _repository.LastCriteria!;
        Assert.Equal(new DateTimeOffset(2026, 12, 1, 3, 0, 0, TimeSpan.Zero), criteria.DueFromUtc);
        Assert.Equal(new DateTimeOffset(2026, 12, 2, 3, 0, 0, TimeSpan.Zero), criteria.DueToUtc);
    }

    [Fact]
    public async Task Search_applies_defaults_and_parses_names_case_insensitively()
    {
        await _service.SearchAsync(new SearchTasksRequest(Title: "  relat ", Status: "done", SortBy: "TITLE", SortDirection: "DESC"));

        var criteria = _repository.LastCriteria!;
        Assert.Equal("relat", criteria.TitleContains);
        Assert.Equal(TaskItemStatus.Done, criteria.Status);
        Assert.Equal(TaskSortField.Title, criteria.SortBy);
        Assert.True(criteria.Descending);
        Assert.Equal(1, criteria.Page);
        Assert.Equal(TaskService.DefaultPageSize, criteria.PageSize);
    }

    [Theory]
    [InlineData("Date", "01/12/2026")]
    [InlineData("Status", "1")]
    [InlineData("Status", "Finalizado")]
    [InlineData("SortBy", "prioridade")]
    [InlineData("SortDirection", "up")]
    public async Task Search_rejects_invalid_values(string property, string value)
    {
        var request = property switch
        {
            "Date" => new SearchTasksRequest(Date: value),
            "Status" => new SearchTasksRequest(Status: value),
            "SortBy" => new SearchTasksRequest(SortBy: value),
            _ => new SearchTasksRequest(SortDirection: value)
        };

        var ex = await Assert.ThrowsAsync<ValidationException>(() => _service.SearchAsync(request));
        Assert.Contains(ex.Errors, e => e.PropertyName == property);
    }

    [Theory]
    [InlineData(0, 10)]
    [InlineData(1, 0)]
    [InlineData(1, 101)]
    public async Task Search_rejects_out_of_range_paging(int page, int pageSize)
    {
        await Assert.ThrowsAsync<ValidationException>(() =>
            _service.SearchAsync(new SearchTasksRequest(Page: page, PageSize: pageSize)));
    }
}
