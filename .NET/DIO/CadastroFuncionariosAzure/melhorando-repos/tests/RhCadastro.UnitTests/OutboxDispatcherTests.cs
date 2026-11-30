using Microsoft.Extensions.Logging.Abstractions;
using Microsoft.Extensions.Options;
using Microsoft.Extensions.Time.Testing;
using RhCadastro.Application;
using RhCadastro.Domain;

namespace RhCadastro.UnitTests;

public sealed class OutboxDispatcherTests
{
    private readonly FakeTimeProvider _clock = new(Samples.Now);
    private readonly InMemoryStore _store = new();
    private readonly FakeAuditLog _log = new();
    private readonly OutboxOptions _options = new() { MaxAttempts = 3, BaseDelay = TimeSpan.FromSeconds(10), MaxDelay = TimeSpan.FromSeconds(15), BatchSize = 10 };
    private readonly OutboxDispatcher _dispatcher;

    public OutboxDispatcherTests() =>
        _dispatcher = new OutboxDispatcher(_store, _log, _clock, Options.Create(_options), NullLogger<OutboxDispatcher>.Instance);

    private AuditOutboxMessage Enqueue(AuditAction action = AuditAction.Inclusao)
    {
        var employee = Employee.Create(Samples.Data(), _clock);
        var message = AuditOutboxMessage.Create(employee.ToSnapshot(), action, [], _clock.GetUtcNow());
        _store.Outbox.Add(message);
        return message;
    }

    [Fact]
    public async Task Publishes_pending_messages_and_marks_them_processed()
    {
        var message = Enqueue();

        Assert.Equal(1, await _dispatcher.DispatchAsync(default));

        Assert.Equal(Samples.Now, message.ProcessedAt);
        Assert.Single(_log.Rows);
        Assert.Equal(0, await _dispatcher.DispatchAsync(default));
    }

    [Fact]
    public async Task Failure_schedules_retry_with_backoff()
    {
        var message = Enqueue();
        _log.ShouldFail = _ => true;

        Assert.Equal(0, await _dispatcher.DispatchAsync(default));

        Assert.Null(message.ProcessedAt);
        Assert.Equal(1, message.Attempts);
        Assert.Equal(Samples.Now.AddSeconds(10), message.NextAttemptAt);
        Assert.Equal("Table Storage indisponível.", message.LastError);
    }

    [Fact]
    public async Task Message_is_not_retried_before_its_delay()
    {
        Enqueue();
        _log.ShouldFail = _ => true;
        await _dispatcher.DispatchAsync(default);
        _log.ShouldFail = _ => false;

        _clock.Advance(TimeSpan.FromSeconds(9));
        Assert.Equal(0, await _dispatcher.DispatchAsync(default));

        _clock.Advance(TimeSpan.FromSeconds(1));
        Assert.Equal(1, await _dispatcher.DispatchAsync(default));
        Assert.Single(_log.Rows);
    }

    [Fact]
    public async Task Backoff_is_exponential_and_capped()
    {
        var message = Enqueue();
        _options.MaxAttempts = 10;
        _log.ShouldFail = _ => true;

        await _dispatcher.DispatchAsync(default);
        _clock.SetUtcNow(message.NextAttemptAt);
        await _dispatcher.DispatchAsync(default);

        Assert.Equal(2, message.Attempts);
        Assert.Equal(_clock.GetUtcNow().AddSeconds(15), message.NextAttemptAt);
    }

    [Fact]
    public async Task Message_becomes_poison_after_max_attempts_and_is_not_picked_again()
    {
        var message = Enqueue();
        _log.ShouldFail = _ => true;

        for (var i = 0; i < _options.MaxAttempts; i++)
        {
            await _dispatcher.DispatchAsync(default);
            _clock.Advance(TimeSpan.FromMinutes(1));
        }

        Assert.NotNull(message.PoisonedAt);
        Assert.Equal(3, _log.Calls);
        _log.ShouldFail = _ => false;
        await _dispatcher.DispatchAsync(default);
        Assert.Equal(3, _log.Calls);
        Assert.Empty(_log.Rows);
    }

    [Fact]
    public async Task One_failure_does_not_block_the_rest_of_the_batch()
    {
        var failing = Enqueue();
        var ok = Enqueue(AuditAction.Remocao);
        _log.ShouldFail = e => e.EntryId == failing.Id;

        Assert.Equal(1, await _dispatcher.DispatchAsync(default));

        Assert.NotNull(ok.ProcessedAt);
        Assert.Null(failing.ProcessedAt);
    }

    [Fact]
    public async Task Respects_batch_size()
    {
        _options.BatchSize = 2;
        for (var i = 0; i < 5; i++)
            Enqueue();

        Assert.Equal(2, await _dispatcher.DispatchAsync(default));
        Assert.Equal(2, await _dispatcher.DispatchAsync(default));
        Assert.Equal(1, await _dispatcher.DispatchAsync(default));
    }

    [Fact]
    public async Task Redelivery_of_the_same_entry_keeps_a_single_row()
    {
        var message = Enqueue();

        await _log.AppendAsync(message.ToEntry(), default);
        await _dispatcher.DispatchAsync(default);

        Assert.Single(_log.Rows);
        Assert.Equal(message.ToEntry().RowKey, AuditKeys.RowKey(message.OccurredAt, message.Id));
    }

    [Fact]
    public void Row_keys_sort_newest_first()
    {
        var id = Guid.NewGuid();
        var older = AuditKeys.RowKey(Samples.Now, id);
        var newer = AuditKeys.RowKey(Samples.Now.AddTicks(1), id);

        Assert.True(string.CompareOrdinal(newer, older) < 0);
        Assert.Equal(19 + 1 + 32, older.Length);
    }

    [Fact]
    public void Entry_round_trips_changes()
    {
        var employee = Employee.Create(Samples.Data(), _clock);
        FieldChange[] changes = [new("salario", "1.00", "2.00")];

        var entry = AuditOutboxMessage.Create(employee.ToSnapshot(), AuditAction.Atualizacao, changes, Samples.Now).ToEntry();

        Assert.Equal(changes, entry.Changes);
        Assert.Equal(employee.Id.ToString("D"), entry.PartitionKey);
    }
}
