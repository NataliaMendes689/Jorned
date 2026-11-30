using Azure.Data.Tables;
using Azure.Identity;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Hosting;
using Microsoft.Extensions.Logging;
using Microsoft.Extensions.Options;
using RhCadastro.Application;

namespace RhCadastro.Infrastructure;

public static class DependencyInjection
{
    public const string ConnectionStringName = "RhCadastro";

    public static IServiceCollection AddInfrastructure(this IServiceCollection services, IConfiguration configuration)
    {
        services.AddDbContext<RhDbContext>((sp, options) =>
            options.UseSqlServer(
                sp.GetRequiredService<IConfiguration>().GetConnectionString(ConnectionStringName),
                sql => sql.EnableRetryOnFailure()));

        services.AddScoped<EmployeeRepository>();
        services.AddScoped<IEmployeeRepository>(sp => sp.GetRequiredService<EmployeeRepository>());
        services.AddScoped<IAuditOutbox>(sp => sp.GetRequiredService<EmployeeRepository>());
        services.AddScoped<IUnitOfWork>(sp => sp.GetRequiredService<EmployeeRepository>());
        services.AddScoped<IOutboxStore, EfOutboxStore>();

        services.AddOptions<AuditStorageOptions>()
            .Bind(configuration.GetSection(AuditStorageOptions.Section))
            .Validate(o => !string.IsNullOrWhiteSpace(o.ConnectionString) || o.TableServiceUri is not null,
                "Informe AuditStorage:ConnectionString (desenvolvimento) ou AuditStorage:TableServiceUri (Azure).")
            .ValidateOnStart();
        services.AddOptions<OutboxOptions>().Bind(configuration.GetSection(OutboxOptions.Section));

        services.AddSingleton(sp =>
        {
            var o = sp.GetRequiredService<IOptions<AuditStorageOptions>>().Value;
            return string.IsNullOrWhiteSpace(o.ConnectionString)
                ? new TableServiceClient(o.TableServiceUri, new DefaultAzureCredential())
                : new TableServiceClient(o.ConnectionString);
        });
        services.AddSingleton(sp => sp.GetRequiredService<TableServiceClient>()
            .GetTableClient(sp.GetRequiredService<IOptions<AuditStorageOptions>>().Value.TableName));
        services.AddSingleton<IEmployeeAuditLog, TableEmployeeAuditLog>();

        services.AddHostedService<OutboxDispatcherService>();
        services.AddHealthChecks()
            .AddDbContextCheck<RhDbContext>("sqlserver")
            .AddCheck<TableStorageHealthCheck>("table-storage");

        return services;
    }
}

/// <summary>Executa o <see cref="OutboxDispatcher"/> periodicamente em segundo plano.</summary>
internal sealed class OutboxDispatcherService(
    IServiceScopeFactory scopes,
    IOptions<OutboxOptions> options,
    TimeProvider clock,
    ILogger<OutboxDispatcherService> logger) : BackgroundService
{
    protected override async Task ExecuteAsync(CancellationToken stoppingToken)
    {
        using var timer = new PeriodicTimer(options.Value.PollingInterval, clock);
        do
        {
            try
            {
                await using var scope = scopes.CreateAsyncScope();
                var dispatcher = scope.ServiceProvider.GetRequiredService<OutboxDispatcher>();
                while (await dispatcher.DispatchAsync(stoppingToken) > 0)
                {
                    // Esvazia o backlog antes de aguardar o próximo ciclo.
                }
            }
            catch (Exception ex) when (!stoppingToken.IsCancellationRequested)
            {
                logger.LogError(ex, "Falha no ciclo de despacho da outbox de auditoria.");
            }
        }
        while (await timer.WaitForNextTickAsync(stoppingToken));
    }
}
