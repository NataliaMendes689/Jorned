using System.Globalization;
using System.Text;

namespace FilmesAnalytics.Domain;

/// <summary>Resultado tabular genérico (colunas e linhas já formatadas como texto).</summary>
public sealed record TabelaResultado(IReadOnlyList<string> Colunas, IReadOnlyList<IReadOnlyList<string>> Linhas)
{
    /// <summary>Cria a tabela projetando cada item em células na ordem de <paramref name="colunas"/>.</summary>
    public static TabelaResultado De<T>(IEnumerable<T> itens, IReadOnlyList<string> colunas, Func<T, IReadOnlyList<object?>> celulas)
    {
        var linhas = itens
            .Select(item => (IReadOnlyList<string>)celulas(item).Select(Formatar).ToArray())
            .ToArray();
        return new TabelaResultado(colunas, linhas);
    }

    private static string Formatar(object? valor) => valor switch
    {
        null => "NULL",
        IFormattable formatavel => formatavel.ToString(null, CultureInfo.InvariantCulture),
        _ => valor.ToString() ?? string.Empty,
    };
}

/// <summary>Formata uma <see cref="TabelaResultado"/> como texto alinhado para o terminal.</summary>
public static class FormatadorTabela
{
    /// <summary>
    /// Gera cabeçalho, separador, linhas e rodapé com a contagem.
    /// Colunas cujos valores são todos numéricos ficam alinhadas à direita.
    /// </summary>
    public static string Formatar(TabelaResultado tabela)
    {
        ArgumentNullException.ThrowIfNull(tabela);
        var quantidadeColunas = tabela.Colunas.Count;
        foreach (var linha in tabela.Linhas)
        {
            if (linha.Count != quantidadeColunas)
            {
                throw new ArgumentException("Todas as linhas devem ter a mesma quantidade de colunas do cabeçalho.", nameof(tabela));
            }
        }

        var larguras = new int[quantidadeColunas];
        var numericas = new bool[quantidadeColunas];
        for (var c = 0; c < quantidadeColunas; c++)
        {
            larguras[c] = Math.Max(tabela.Colunas[c].Length, tabela.Linhas.Select(l => l[c].Length).DefaultIfEmpty(0).Max());
            numericas[c] = tabela.Linhas.Count > 0 && tabela.Linhas.All(l => EhNumero(l[c]));
        }

        var texto = new StringBuilder();
        texto.AppendLine(Montar(tabela.Colunas, larguras, numericas));
        texto.AppendLine(string.Join("-+-", larguras.Select(l => new string('-', l))));
        foreach (var linha in tabela.Linhas)
        {
            texto.AppendLine(Montar(linha, larguras, numericas));
        }

        var total = tabela.Linhas.Count;
        texto.Append(CultureInfo.InvariantCulture, $"({total} {(total == 1 ? "linha" : "linhas")})");
        return texto.ToString();
    }

    private static string Montar(IReadOnlyList<string> celulas, int[] larguras, bool[] numericas) =>
        string.Join(" | ", celulas.Select((valor, c) => numericas[c] ? valor.PadLeft(larguras[c]) : valor.PadRight(larguras[c]))).TrimEnd();

    private static bool EhNumero(string valor) =>
        decimal.TryParse(valor, NumberStyles.Number, CultureInfo.InvariantCulture, out _);
}
