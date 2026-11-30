namespace FilmesAnalytics.Domain;

/// <summary>Validação dos parâmetros aceitos pelas consultas antes de chegarem ao banco.</summary>
public static class ParametrosConsulta
{
    /// <summary>Ano do primeiro filme registrado; anos anteriores são rejeitados.</summary>
    public const int AnoMinimo = 1888;

    /// <summary>Limite superior aceito para anos de lançamento.</summary>
    public const int AnoMaximo = 2100;

    /// <summary>Tamanho da coluna <c>Filmes.Nome</c>.</summary>
    public const int TamanhoMaximoTitulo = 50;

    /// <summary>Tamanho da coluna <c>Generos.Genero</c>.</summary>
    public const int TamanhoMaximoGenero = 20;

    /// <summary>Maior quantidade aceita em consultas de ranking (TOP).</summary>
    public const int TopMaximo = 100;

    /// <summary>Garante que o ano está entre <see cref="AnoMinimo"/> e <see cref="AnoMaximo"/>.</summary>
    public static int ValidarAno(int ano)
    {
        if (ano is < AnoMinimo or > AnoMaximo)
        {
            throw new ArgumentOutOfRangeException(nameof(ano), ano, $"O ano deve estar entre {AnoMinimo} e {AnoMaximo}.");
        }

        return ano;
    }

    /// <summary>Remove espaços nas bordas e rejeita texto vazio ou maior que <paramref name="tamanhoMaximo"/>.</summary>
    public static string ValidarTexto(string? valor, int tamanhoMaximo, string nomeParametro)
    {
        var normalizado = valor?.Trim();
        if (string.IsNullOrEmpty(normalizado))
        {
            throw new ArgumentException("O valor não pode ser vazio.", nomeParametro);
        }

        if (normalizado.Length > tamanhoMaximo)
        {
            throw new ArgumentException($"O valor deve ter no máximo {tamanhoMaximo} caracteres.", nomeParametro);
        }

        return normalizado;
    }

    /// <summary>Valida uma faixa exclusiva de duração (minutos): ambos não negativos e mínimo menor que máximo.</summary>
    public static (int Minimo, int Maximo) ValidarFaixaDuracao(int minimo, int maximo)
    {
        if (minimo < 0)
        {
            throw new ArgumentOutOfRangeException(nameof(minimo), minimo, "A duração mínima não pode ser negativa.");
        }

        if (maximo <= minimo)
        {
            throw new ArgumentException("A duração máxima deve ser maior que a mínima.", nameof(maximo));
        }

        return (minimo, maximo);
    }

    /// <summary>Garante que a quantidade de linhas do ranking está entre 1 e <see cref="TopMaximo"/>.</summary>
    public static int ValidarTop(int top)
    {
        if (top is < 1 or > TopMaximo)
        {
            throw new ArgumentOutOfRangeException(nameof(top), top, $"A quantidade deve estar entre 1 e {TopMaximo}.");
        }

        return top;
    }
}
