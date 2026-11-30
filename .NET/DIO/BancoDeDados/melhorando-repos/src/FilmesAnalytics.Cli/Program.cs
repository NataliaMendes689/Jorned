using System.Text;
using FilmesAnalytics.Cli;
using FilmesAnalytics.Domain;
using FilmesAnalytics.Infrastructure;
using Microsoft.Data.SqlClient;

Console.OutputEncoding = Encoding.UTF8;

const string VariavelConexao = "FILMES_CONNECTION_STRING";
const string ConexaoPadrao = "Server=localhost,14333;Database=Filmes;User Id=sa;Password=Dev_Only_Passw0rd!;TrustServerCertificate=True";

using var cancelamento = new CancellationTokenSource();
Console.CancelKeyPress += (_, e) =>
{
    e.Cancel = true;
    cancelamento.Cancel();
};

try
{
    var comando = ArgumentosCli.Interpretar(args);
    var conexao = Environment.GetEnvironmentVariable(VariavelConexao) is { Length: > 0 } valor ? valor : ConexaoPadrao;

    switch (comando.Acao)
    {
        case "listar":
            Console.WriteLine("Uso: FilmesAnalytics.Cli <numero> [--ano N] [--apos N] [--titulo T] [--genero G] [--min N] [--max N] [--top N]");
            Console.WriteLine("     FilmesAnalytics.Cli instalar   (cria o banco e aplica V001..V003)");
            Console.WriteLine($"Conexão lida da variável {VariavelConexao}.");
            Console.WriteLine();
            foreach (var consulta in CatalogoConsultas.Todas)
            {
                Console.WriteLine($"{consulta.Numero,3}  {consulta.Descricao}");
            }

            return 0;

        case "instalar":
            var banco = new SqlConnectionStringBuilder(conexao).InitialCatalog;
            await SqlScripts.AplicarAsync(conexao, banco, cancelamento.Token);
            Console.WriteLine($"Banco '{banco}' pronto ({string.Join(", ", SqlScripts.ListarVersionados())}).");
            return 0;

        default:
            var selecionada = CatalogoConsultas.Obter(comando.Numero)
                ?? throw new ArgumentException($"Consulta {comando.Numero} não existe. Use 'listar'.");
            var tabela = await selecionada.Executar(new FilmesQueries(conexao), comando.Opcoes, cancelamento.Token);
            Console.WriteLine($"{selecionada.Numero} - {selecionada.Descricao}");
            Console.WriteLine(FormatadorTabela.Formatar(tabela));
            return 0;
    }
}
catch (ArgumentException ex)
{
    Console.Error.WriteLine(ex.Message);
    return 2;
}
catch (SqlException ex)
{
    Console.Error.WriteLine($"Erro no SQL Server: {ex.Message}");
    return 1;
}
catch (OperationCanceledException)
{
    Console.Error.WriteLine("Operação cancelada.");
    return 130;
}
