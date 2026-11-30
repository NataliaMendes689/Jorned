using System.Globalization;

namespace FilmesAnalytics.Cli;

/// <summary>Comando interpretado a partir dos argumentos: listar, instalar ou executar uma consulta.</summary>
public sealed record ComandoCli(string Acao, int Numero, OpcoesConsulta Opcoes);

/// <summary>Interpretação dos argumentos de linha de comando.</summary>
public static class ArgumentosCli
{
    /// <summary>
    /// Aceita <c>listar</c>, <c>instalar</c> ou <c>&lt;numero&gt; [--ano N] [--apos N] [--titulo T] [--genero G] [--min N] [--max N] [--top N]</c>.
    /// </summary>
    public static ComandoCli Interpretar(IReadOnlyList<string> args)
    {
        ArgumentNullException.ThrowIfNull(args);
        if (args.Count == 0 || args[0] is "listar" or "--help" or "-h")
        {
            return new ComandoCli("listar", 0, new OpcoesConsulta());
        }

        if (args[0] == "instalar")
        {
            return new ComandoCli("instalar", 0, new OpcoesConsulta());
        }

        if (!int.TryParse(args[0], NumberStyles.None, CultureInfo.InvariantCulture, out var numero))
        {
            throw new ArgumentException($"Comando desconhecido: '{args[0]}'.", nameof(args));
        }

        var opcoes = new OpcoesConsulta();
        for (var i = 1; i < args.Count; i += 2)
        {
            if (i + 1 >= args.Count)
            {
                throw new ArgumentException($"A opção '{args[i]}' exige um valor.", nameof(args));
            }

            var valor = args[i + 1];
            opcoes = args[i] switch
            {
                "--ano" => opcoes with { Ano = Inteiro(args[i], valor) },
                "--apos" => opcoes with { AnoApos = Inteiro(args[i], valor) },
                "--titulo" => opcoes with { Titulo = valor },
                "--genero" => opcoes with { Genero = valor },
                "--min" => opcoes with { DuracaoMinima = Inteiro(args[i], valor) },
                "--max" => opcoes with { DuracaoMaxima = Inteiro(args[i], valor) },
                "--top" => opcoes with { Top = Inteiro(args[i], valor) },
                _ => throw new ArgumentException($"Opção desconhecida: '{args[i]}'.", nameof(args)),
            };
        }

        return new ComandoCli("consultar", numero, opcoes);
    }

    private static int Inteiro(string opcao, string valor) =>
        int.TryParse(valor, NumberStyles.AllowLeadingSign, CultureInfo.InvariantCulture, out var numero)
            ? numero
            : throw new ArgumentException($"A opção '{opcao}' exige um número inteiro, recebido '{valor}'.", nameof(valor));
}
