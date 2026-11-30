using Microsoft.Extensions.Logging;
using Microsoft.Extensions.Options;

namespace RhCadastro.Application;

/// <summary>Configuração do despacho da outbox de auditoria.</summary>
public sealed class OutboxOptions
{
    public const string Section = "Outbox";

    public TimeSpan PollingInterval { get; set; } = TimeSpan.FromSeconds(2);
    public int BatchSize { get; set; } = 50;
    public int MaxAttempts { get; set; } = 8;
    public TimeSpan BaseDelay { get; set; } = TimeSpan.FromSeconds(1);
    public TimeSpan MaxDelay { get; set; } = TimeSpan.FromMinutes(5);
}

/// <summary>Publica no log as mensagens pendentes, com nova tentativa exponencial e quarentena ("poison").</summary>
public sealed class OutboxDispatcher(
    IOutboxStore store,
    IEmployeeAuditLog auditLog,
    TimeProvider clock,
    IOptions<OutboxOptions> options,
    ILogger<OutboxDispatcher> logger)
{
    /// <summary>Processa um lote e devolve quantas mensagens foram publicadas.</summary>
    public async Task<int> DispatchAsync(CancellationToken cancellationToken)
    {
        var settings = options.Value;
        var due = await store.GetDueAsync(clock.GetUtcNow(), settings.BatchSize, cancellationToken);
        var published = 0;

        foreach (var message in due)
        {
            try
            {
                await auditLog.AppendAsync(message.ToEntry(), cancellationToken);
                message.MarkProcessed(clock.GetUtcNow());
                published++;
            }
            catch (Exception ex) when (ex is not OperationCanceledException || !cancellationToken.IsCancellationRequested)
            {
                message.MarkFailed(ex.Message, clock.GetUtcNow(), settings.MaxAttempts, settings.BaseDelay, settings.MaxDelay);
                if (message.PoisonedAt is not null)
                    logger.LogError(ex, "Mensagem de auditoria {MessageId} movida para quarentena após {Attempts} tentativas.", message.Id, message.Attempts);
                else
                    logger.LogWarning(ex, "Falha ao publicar a auditoria {MessageId} (tentativa {Attempts}).", message.Id, message.Attempts);
            }
        }

        if (due.Count > 0)
            await store.SaveAsync(cancellationToken);

        return published;
    }
}
