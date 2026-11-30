using System.Globalization;
using System.Text.Json;
using RhCadastro.Domain;

namespace RhCadastro.Application;

/// <summary>Tipo de alteração registrada no log (mesmos nomes do desafio oficial).</summary>
public enum AuditAction
{
    Inclusao,
    Atualizacao,
    Remocao
}

/// <summary>Registro de auditoria de uma alteração de funcionário.</summary>
public sealed record AuditEntry(
    Guid EntryId,
    Guid EmployeeId,
    AuditAction Action,
    DateTimeOffset OccurredAt,
    string SnapshotJson,
    IReadOnlyList<FieldChange> Changes)
{
    /// <summary>Chave de linha determinística: ticks invertidos (mais recente primeiro) + id da entrada.</summary>
    public string RowKey => AuditKeys.RowKey(OccurredAt, EntryId);

    public string PartitionKey => AuditKeys.PartitionKey(EmployeeId);
}

/// <summary>Convenções de chave da tabela de auditoria.</summary>
public static class AuditKeys
{
    public static string PartitionKey(Guid employeeId) => employeeId.ToString("D");

    public static string RowKey(DateTimeOffset occurredAt, Guid entryId) =>
        (DateTimeOffset.MaxValue.UtcTicks - occurredAt.UtcTicks).ToString("D19", CultureInfo.InvariantCulture) + "_" + entryId.ToString("N");
}

/// <summary>Porta de saída para o armazenamento do histórico (Azure Table Storage em produção).</summary>
public interface IEmployeeAuditLog
{
    /// <summary>Grava a entrada; deve ser idempotente pela <see cref="AuditEntry.RowKey"/>.</summary>
    Task AppendAsync(AuditEntry entry, CancellationToken cancellationToken);

    /// <summary>Histórico do funcionário, do mais recente para o mais antigo.</summary>
    Task<IReadOnlyList<AuditEntry>> GetHistoryAsync(Guid employeeId, CancellationToken cancellationToken);
}

/// <summary>Mensagem da outbox transacional, gravada na mesma transação da alteração no SQL.</summary>
public sealed class AuditOutboxMessage
{
    private AuditOutboxMessage()
    {
        Snapshot = string.Empty;
        Changes = string.Empty;
    }

    public Guid Id { get; private set; }
    public Guid EmployeeId { get; private set; }
    public AuditAction Action { get; private set; }
    public DateTimeOffset OccurredAt { get; private set; }
    public string Snapshot { get; private set; }
    public string Changes { get; private set; }
    public int Attempts { get; private set; }
    public DateTimeOffset NextAttemptAt { get; private set; }
    public DateTimeOffset? ProcessedAt { get; private set; }
    public DateTimeOffset? PoisonedAt { get; private set; }
    public string? LastError { get; private set; }

    public static AuditOutboxMessage Create(EmployeeSnapshot snapshot, AuditAction action, IReadOnlyList<FieldChange> changes, DateTimeOffset now) => new()
    {
        Id = Guid.CreateVersion7(now),
        EmployeeId = snapshot.Id,
        Action = action,
        OccurredAt = now,
        NextAttemptAt = now,
        Snapshot = JsonSerializer.Serialize(snapshot, AuditJson.Options),
        Changes = JsonSerializer.Serialize(changes, AuditJson.Options)
    };

    public AuditEntry ToEntry() => new(
        Id,
        EmployeeId,
        Action,
        OccurredAt,
        Snapshot,
        JsonSerializer.Deserialize<List<FieldChange>>(Changes, AuditJson.Options) ?? []);

    public void MarkProcessed(DateTimeOffset now)
    {
        ProcessedAt = now;
        LastError = null;
    }

    /// <summary>Registra a falha; após <paramref name="maxAttempts"/> tentativas a mensagem vira "poison".</summary>
    public void MarkFailed(string error, DateTimeOffset now, int maxAttempts, TimeSpan baseDelay, TimeSpan maxDelay)
    {
        Attempts++;
        LastError = error.Length > 2000 ? error[..2000] : error;

        if (Attempts >= maxAttempts)
        {
            PoisonedAt = now;
            return;
        }

        var exponential = baseDelay.TotalMilliseconds * Math.Pow(2, Attempts - 1);
        NextAttemptAt = now + TimeSpan.FromMilliseconds(Math.Min(exponential, maxDelay.TotalMilliseconds));
    }
}

/// <summary>Opções de serialização compartilhadas pelo log de auditoria.</summary>
public static class AuditJson
{
    public static readonly JsonSerializerOptions Options = new(JsonSerializerDefaults.Web);
}
