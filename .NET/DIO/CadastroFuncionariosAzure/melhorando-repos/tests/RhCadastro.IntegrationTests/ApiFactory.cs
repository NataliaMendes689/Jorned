using System.Text.Json;
using System.Text.Json.Serialization;
using Azure.Data.Tables;
using Microsoft.AspNetCore.Hosting;
using Microsoft.AspNetCore.Mvc.Testing;
using Microsoft.Data.SqlClient;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.DependencyInjection;
using RhCadastro.Infrastructure;
using Testcontainers.Azurite;
using Testcontainers.MsSql;

namespace RhCadastro.IntegrationTests;

/// <summary>API real sobre SQL Server 2022 e Azurite em contêineres.</summary>
public sealed class ApiFactory : WebApplicationFactory<Program>, IAsyncLifetime
{
    public const string TableName = "FuncionarioLogTestes";

    public static readonly JsonSerializerOptions Json = new(JsonSerializerDefaults.Web)
    {
        Converters = { new JsonStringEnumConverter() }
    };

    private readonly MsSqlContainer _sql = new MsSqlBuilder("mcr.microsoft.com/mssql/server:2022-latest").Build();

    private readonly AzuriteContainer _azurite = new AzuriteBuilder("mcr.microsoft.com/azure-storage/azurite:latest")
        .WithInMemoryPersistence()
        .WithCommand("--skipApiVersionCheck")
        .Build();

    private string _sqlConnection = string.Empty;

    public string StorageConnection { get; private set; } = string.Empty;

    public TableClient Table => new(StorageConnection, TableName);

    public async Task InitializeAsync()
    {
        await Task.WhenAll(_sql.StartAsync(), _azurite.StartAsync());
        _sqlConnection = new SqlConnectionStringBuilder(_sql.GetConnectionString()) { InitialCatalog = "RhCadastro" }.ConnectionString;
        StorageConnection = _azurite.GetConnectionString();

        await using var scope = Services.CreateAsyncScope();
        await scope.ServiceProvider.GetRequiredService<RhDbContext>().Database.MigrateAsync();
        await Table.CreateIfNotExistsAsync();
    }

    protected override void ConfigureWebHost(IWebHostBuilder builder)
    {
        builder.UseEnvironment("Testing");
        builder.UseSetting("ConnectionStrings:" + DependencyInjection.ConnectionStringName, _sqlConnection);
        builder.UseSetting("AuditStorage:ConnectionString", StorageConnection);
        builder.UseSetting("AuditStorage:TableName", TableName);
        builder.UseSetting("Outbox:PollingInterval", "00:00:00.100");
    }

    async Task IAsyncLifetime.DisposeAsync()
    {
        await base.DisposeAsync();
        await Task.WhenAll(_sql.DisposeAsync().AsTask(), _azurite.DisposeAsync().AsTask());
    }
}

[CollectionDefinition(Name)]
public sealed class ApiCollection : ICollectionFixture<ApiFactory>
{
    public const string Name = "api";
}
