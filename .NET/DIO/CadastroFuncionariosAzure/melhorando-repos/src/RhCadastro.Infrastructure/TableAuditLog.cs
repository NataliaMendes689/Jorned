using System.Text.Json;
using Azure;
using Azure.Data.Tables;
using Microsoft.Extensions.Diagnostics.HealthChecks;
using Microsoft.Extensions.Options;
using RhCadastro.Application;
using RhCadastro.Domain;

namespace RhCadastro.Infrastructure;

/// <summary>Configuração do Table Storage: connection string só em desenvolvimento; no Azure, URI + identidade gerenciada.</summary>
public sealed class AuditStorageOptions
{
    public const string Section = "AuditStorage";

    public string? ConnectionString { get; set; }
    public Uri? TableServiceUri { get; set; }
    public string TableName { get; set; } = "FuncionarioLog";
}

/// <summary>Entidade gravada na tabela: PartitionKey = id do funcionário, RowKey = ticks invertidos.</summary>
internal sealed class AuditTableEntity : ITableEntity
{
    public string PartitionKey { get; set; } = string.Empty;
    public string RowKey { get; set; } = string.Empty;
    public DateTimeOffset? Timestamp { get; set; }
    public ETag ETag { get; set; }

    public string EntryId { get; set; } = string.Empty;
    public string Acao { get; set; } = string.Empty;
    public DateTimeOffset OcorridoEm { get; set; }
    public string Snapshot { get; set; } = string.Empty;
    public string Alteracoes { get; set; } = "[]";
}

internal sealed class TableEmployeeAuditLog(TableClient table) : IEmployeeAuditLog
{
    private int _tableReady;

    public async Task AppendAsync(AuditEntry entry, CancellationToken cancellationToken)
    {
        await EnsureTableAsync(cancellationToken);
        var entity = new AuditTableEntity
        {
            PartitionKey = entry.PartitionKey,
            RowKey = entry.RowKey,
            EntryId = entry.EntryId.ToString("D"),
            Acao = entry.Action.ToString(),
            OcorridoEm = entry.OccurredAt,
            Snapshot = entry.SnapshotJson,
            Alteracoes = JsonSerializer.Serialize(entry.Changes, AuditJson.Options)
        };

        try
        {
            await table.AddEntityAsync(entity, cancellationToken);
        }
        catch (RequestFailedException ex) when (ex.Status == 409)
        {
            // Idempotência: a mesma RowKey já foi gravada numa tentativa anterior.
        }
    }

    public async Task<IReadOnlyList<AuditEntry>> GetHistoryAsync(Guid employeeId, CancellationToken cancellationToken)
    {
        await EnsureTableAsync(cancellationToken);
        var partition = AuditKeys.PartitionKey(employeeId);
        var entries = new List<AuditEntry>();
        await foreach (var e in table.QueryAsync<AuditTableEntity>(x => x.PartitionKey == partition, cancellationToken: cancellationToken))
        {
            entries.Add(new AuditEntry(
                Guid.Parse(e.EntryId),
                employeeId,
                Enum.Parse<AuditAction>(e.Acao),
                e.OcorridoEm,
                e.Snapshot,
                JsonSerializer.Deserialize<List<FieldChange>>(e.Alteracoes, AuditJson.Options) ?? []));
        }

        return entries;
    }

    private async Task EnsureTableAsync(CancellationToken cancellationToken)
    {
        if (Volatile.Read(ref _tableReady) == 1)
            return;
        await table.CreateIfNotExistsAsync(cancellationToken);
        Volatile.Write(ref _tableReady, 1);
    }
}

internal sealed class TableStorageHealthCheck(TableServiceClient service, IOptions<AuditStorageOptions> options) : IHealthCheck
{
    public async Task<HealthCheckResult> CheckHealthAsync(HealthCheckContext context, CancellationToken cancellationToken = default)
    {
        try
        {
            await service.GetTableClient(options.Value.TableName).CreateIfNotExistsAsync(cancellationToken);
            return HealthCheckResult.Healthy();
        }
        catch (Exception ex)
        {
            return new HealthCheckResult(context.Registration.FailureStatus, "Table Storage indisponível.", ex);
        }
    }
}
