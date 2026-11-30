using FilmesAnalytics.Infrastructure;
using Microsoft.Data.SqlClient;
using Testcontainers.MsSql;
using Xunit;

namespace FilmesAnalytics.Tests;

/// <summary>
/// Um único SQL Server 2022 em contêiner com dois bancos: <c>Filmes</c>, criado pelo script oficial do desafio,
/// e <c>FilmesAnalytics</c>, criado pelos scripts versionados V001..V003.
/// </summary>
public sealed class SqlServerFixture : IAsyncLifetime
{
    /// <summary>Nome do banco criado pelos scripts versionados.</summary>
    public const string BancoVersionado = "FilmesAnalytics";

    private readonly MsSqlContainer _container = new MsSqlBuilder("mcr.microsoft.com/mssql/server:2022-latest").Build();

    /// <summary>Conexão com o servidor (banco master).</summary>
    public string ConexaoServidor { get; private set; } = string.Empty;

    /// <summary>Conexão com o banco criado pelo script oficial.</summary>
    public string ConexaoOficial { get; private set; } = string.Empty;

    /// <summary>Conexão com o banco criado pelos scripts versionados.</summary>
    public string ConexaoVersionada { get; private set; } = string.Empty;

    /// <summary>Caminho de um arquivo da primeira entrega copiado para a saída dos testes.</summary>
    public static string ArquivoOficial(params string[] partes) =>
        Path.Combine([AppContext.BaseDirectory, "Oficial", .. partes]);

    /// <inheritdoc />
    public async Task InitializeAsync()
    {
        await _container.StartAsync();
        ConexaoServidor = _container.GetConnectionString();

        await using (var conexao = new SqlConnection(ConexaoServidor))
        {
            await conexao.OpenAsync();
            await SqlScripts.ExecutarAsync(conexao, await File.ReadAllTextAsync(ArquivoOficial("script-filmes.sql")));
        }

        ConexaoOficial = new SqlConnectionStringBuilder(ConexaoServidor) { InitialCatalog = "Filmes" }.ConnectionString;

        await SqlScripts.AplicarAsync(ConexaoServidor, BancoVersionado);
        ConexaoVersionada = new SqlConnectionStringBuilder(ConexaoServidor) { InitialCatalog = BancoVersionado }.ConnectionString;
    }

    /// <inheritdoc />
    public async Task DisposeAsync() => await _container.DisposeAsync();
}

/// <summary>Compartilha o <see cref="SqlServerFixture"/> entre as classes de teste de integração.</summary>
[CollectionDefinition(Nome)]
public sealed class SqlServerCollection : ICollectionFixture<SqlServerFixture>
{
    /// <summary>Nome da coleção.</summary>
    public const string Nome = "SqlServer";
}
