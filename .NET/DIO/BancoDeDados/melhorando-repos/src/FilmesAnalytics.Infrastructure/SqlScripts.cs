using System.Reflection;
using System.Text.RegularExpressions;
using Microsoft.Data.SqlClient;

namespace FilmesAnalytics.Infrastructure;

/// <summary>Divisão de scripts T-SQL em lotes e aplicação dos scripts versionados (V001, V002, V003...).</summary>
public static partial class SqlScripts
{
    private const string PrefixoRecurso = "FilmesAnalytics.Sql.";

    /// <summary>Separa o script nas linhas que contêm apenas <c>GO</c> (como o sqlcmd), descartando lotes vazios.</summary>
    public static IReadOnlyList<string> DividirEmLotes(string script)
    {
        ArgumentNullException.ThrowIfNull(script);
        return SeparadorGo().Split(script)
            .Select(lote => lote.Trim())
            .Where(lote => lote.Length > 0)
            .ToArray();
    }

    /// <summary>Nomes dos scripts versionados embutidos, em ordem de aplicação.</summary>
    public static IReadOnlyList<string> ListarVersionados() =>
        typeof(SqlScripts).Assembly.GetManifestResourceNames()
            .Where(nome => nome.StartsWith(PrefixoRecurso, StringComparison.Ordinal))
            .Select(nome => nome[PrefixoRecurso.Length..])
            .Order(StringComparer.Ordinal)
            .ToArray();

    /// <summary>Executa cada lote do script na conexão informada.</summary>
    public static async Task ExecutarAsync(SqlConnection conexao, string script, CancellationToken cancellationToken = default)
    {
        ArgumentNullException.ThrowIfNull(conexao);
        foreach (var lote in DividirEmLotes(script))
        {
            await using var comando = new SqlCommand(lote, conexao);
            await comando.ExecuteNonQueryAsync(cancellationToken).ConfigureAwait(false);
        }
    }

    /// <summary>
    /// Cria o banco quando ele não existe e aplica todos os scripts versionados.
    /// Os scripts são idempotentes, então a aplicação pode ser repetida com segurança.
    /// </summary>
    public static async Task AplicarAsync(string connectionStringServidor, string banco, CancellationToken cancellationToken = default)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(banco);
        var servidor = new SqlConnectionStringBuilder(connectionStringServidor) { InitialCatalog = "master" };
        await using (var conexaoMaster = new SqlConnection(servidor.ConnectionString))
        {
            await conexaoMaster.OpenAsync(cancellationToken).ConfigureAwait(false);
            await using var criar = new SqlCommand("IF DB_ID(@Banco) IS NULL BEGIN DECLARE @Sql NVARCHAR(300) = N'CREATE DATABASE ' + QUOTENAME(@Banco); EXEC (@Sql); END", conexaoMaster);
            criar.Parameters.AddWithValue("@Banco", banco);
            await criar.ExecuteNonQueryAsync(cancellationToken).ConfigureAwait(false);
        }

        var destino = new SqlConnectionStringBuilder(connectionStringServidor) { InitialCatalog = banco };
        await using var conexao = new SqlConnection(destino.ConnectionString);
        await conexao.OpenAsync(cancellationToken).ConfigureAwait(false);
        foreach (var nome in ListarVersionados())
        {
            await ExecutarAsync(conexao, LerVersionado(nome), cancellationToken).ConfigureAwait(false);
        }
    }

    /// <summary>Lê o conteúdo de um script versionado embutido.</summary>
    public static string LerVersionado(string nome)
    {
        using var fluxo = typeof(SqlScripts).Assembly.GetManifestResourceStream(PrefixoRecurso + nome)
            ?? throw new ArgumentException($"Script '{nome}' não encontrado.", nameof(nome));
        using var leitor = new StreamReader(fluxo);
        return leitor.ReadToEnd();
    }

    [GeneratedRegex(@"^\s*GO\s*;?\s*$", RegexOptions.Multiline | RegexOptions.IgnoreCase)]
    private static partial Regex SeparadorGo();
}
