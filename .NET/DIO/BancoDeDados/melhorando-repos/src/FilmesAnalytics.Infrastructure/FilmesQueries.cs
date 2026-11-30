using Dapper;
using FilmesAnalytics.Domain;
using Microsoft.Data.SqlClient;

namespace FilmesAnalytics.Infrastructure;

/// <summary>Implementação parametrizada de <see cref="IFilmesQueries"/> com Dapper sobre SQL Server.</summary>
public sealed class FilmesQueries : IFilmesQueries
{
    private const string ColacaoSemAcento = "Latin1_General_CI_AI";

    private readonly string _connectionString;

    /// <summary>Cria as consultas para o banco indicado pela string de conexão.</summary>
    public FilmesQueries(string connectionString)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(connectionString);
        _connectionString = connectionString;
    }

    /// <inheritdoc />
    public Task<IReadOnlyList<FilmeAno>> ListarNomeEAnoAsync(CancellationToken cancellationToken = default) =>
        ConsultarAsync<FilmeAno>(
            """
            SELECT f.Nome, f.Ano
            FROM dbo.Filmes AS f
            ORDER BY f.Id;
            """, null, cancellationToken);

    /// <inheritdoc />
    public Task<IReadOnlyList<Filme>> ListarPorAnoAsync(CancellationToken cancellationToken = default) =>
        ConsultarAsync<Filme>(
            """
            SELECT f.Nome, f.Ano, f.Duracao
            FROM dbo.Filmes AS f
            ORDER BY f.Ano, f.Id;
            """, null, cancellationToken);

    /// <inheritdoc />
    public Task<IReadOnlyList<Filme>> BuscarPorTituloAsync(string titulo, CancellationToken cancellationToken = default)
    {
        var valor = ParametrosConsulta.ValidarTexto(titulo, ParametrosConsulta.TamanhoMaximoTitulo, nameof(titulo));
        return ConsultarAsync<Filme>(
            $"""
            SELECT f.Nome, f.Ano, f.Duracao
            FROM dbo.Filmes AS f
            WHERE f.Nome COLLATE {ColacaoSemAcento} = @Titulo COLLATE {ColacaoSemAcento}
            ORDER BY f.Id;
            """, new { Titulo = valor }, cancellationToken);
    }

    /// <inheritdoc />
    public Task<IReadOnlyList<Filme>> ListarLancadosEmAsync(int ano, CancellationToken cancellationToken = default) =>
        ConsultarAsync<Filme>(
            """
            SELECT f.Nome, f.Ano, f.Duracao
            FROM dbo.Filmes AS f
            WHERE f.Ano = @Ano
            ORDER BY f.Id;
            """, new { Ano = ParametrosConsulta.ValidarAno(ano) }, cancellationToken);

    /// <inheritdoc />
    public Task<IReadOnlyList<Filme>> ListarLancadosAposAsync(int ano, CancellationToken cancellationToken = default) =>
        ConsultarAsync<Filme>(
            """
            SELECT f.Nome, f.Ano, f.Duracao
            FROM dbo.Filmes AS f
            WHERE f.Ano > @Ano
            ORDER BY f.Id;
            """, new { Ano = ParametrosConsulta.ValidarAno(ano) }, cancellationToken);

    /// <inheritdoc />
    public Task<IReadOnlyList<Filme>> ListarPorFaixaDeDuracaoAsync(int minimo, int maximo, CancellationToken cancellationToken = default)
    {
        var faixa = ParametrosConsulta.ValidarFaixaDuracao(minimo, maximo);
        return ConsultarAsync<Filme>(
            """
            SELECT f.Nome, f.Ano, f.Duracao
            FROM dbo.Filmes AS f
            WHERE f.Duracao > @Minimo AND f.Duracao < @Maximo
            ORDER BY f.Duracao, f.Id;
            """, new { faixa.Minimo, faixa.Maximo }, cancellationToken);
    }

    /// <inheritdoc />
    public Task<IReadOnlyList<QuantidadePorAno>> ContarPorAnoAsync(CancellationToken cancellationToken = default) =>
        ConsultarAsync<QuantidadePorAno>(
            """
            SELECT f.Ano, COUNT(*) AS Quantidade
            FROM dbo.Filmes AS f
            GROUP BY f.Ano
            ORDER BY Quantidade DESC, f.Ano;
            """, null, cancellationToken);

    /// <inheritdoc />
    public Task<IReadOnlyList<Ator>> ListarAtoresAsync(CancellationToken cancellationToken = default) =>
        ConsultarAsync<Ator>(
            """
            SELECT a.Id, a.PrimeiroNome, a.UltimoNome, a.Genero
            FROM dbo.Atores AS a
            WHERE a.Genero = 'M'
            ORDER BY a.Id;
            """, null, cancellationToken);

    /// <inheritdoc />
    public Task<IReadOnlyList<Ator>> ListarAtrizesAsync(CancellationToken cancellationToken = default) =>
        ConsultarAsync<Ator>(
            """
            SELECT a.Id, a.PrimeiroNome, a.UltimoNome, a.Genero
            FROM dbo.Atores AS a
            WHERE a.Genero = 'F'
            ORDER BY a.PrimeiroNome, a.UltimoNome, a.Id;
            """, null, cancellationToken);

    /// <inheritdoc />
    public Task<IReadOnlyList<FilmeGenero>> ListarFilmesEGenerosAsync(CancellationToken cancellationToken = default) =>
        ConsultarAsync<FilmeGenero>(
            """
            SELECT f.Nome, g.Genero
            FROM dbo.Filmes AS f
            INNER JOIN dbo.FilmesGenero AS fg ON fg.IdFilme = f.Id
            INNER JOIN dbo.Generos AS g ON g.Id = fg.IdGenero
            ORDER BY g.Id, fg.Id;
            """, null, cancellationToken);

    /// <inheritdoc />
    public Task<IReadOnlyList<FilmeGenero>> ListarFilmesDoGeneroAsync(string genero, CancellationToken cancellationToken = default)
    {
        var valor = ParametrosConsulta.ValidarTexto(genero, ParametrosConsulta.TamanhoMaximoGenero, nameof(genero));
        return ConsultarAsync<FilmeGenero>(
            $"""
            SELECT f.Nome, g.Genero
            FROM dbo.Filmes AS f
            INNER JOIN dbo.FilmesGenero AS fg ON fg.IdFilme = f.Id
            INNER JOIN dbo.Generos AS g ON g.Id = fg.IdGenero
            WHERE g.Genero COLLATE {ColacaoSemAcento} = @Genero COLLATE {ColacaoSemAcento}
            ORDER BY fg.Id;
            """, new { Genero = valor }, cancellationToken);
    }

    /// <inheritdoc />
    public Task<IReadOnlyList<FilmeElenco>> ListarElencoAsync(CancellationToken cancellationToken = default) =>
        ConsultarAsync<FilmeElenco>(
            """
            SELECT f.Nome, a.PrimeiroNome, a.UltimoNome, ef.Papel
            FROM dbo.Filmes AS f
            INNER JOIN dbo.ElencoFilme AS ef ON ef.IdFilme = f.Id
            INNER JOIN dbo.Atores AS a ON a.Id = ef.IdAtor
            ORDER BY ef.Id;
            """, null, cancellationToken);

    /// <inheritdoc />
    public Task<IReadOnlyList<RankingDuracao>> RankingDuracaoPorAnoAsync(CancellationToken cancellationToken = default) =>
        ConsultarAsync<RankingDuracao>(
            """
            SELECT f.Ano, f.Nome, f.Duracao,
                   DENSE_RANK() OVER (PARTITION BY f.Ano ORDER BY f.Duracao DESC) AS Posicao
            FROM dbo.Filmes AS f
            ORDER BY f.Ano, Posicao, f.Nome, f.Id;
            """, null, cancellationToken);

    /// <inheritdoc />
    public Task<IReadOnlyList<AtorFilmes>> AtoresComMaisFilmesAsync(int top, CancellationToken cancellationToken = default) =>
        ConsultarAsync<AtorFilmes>(
            """
            SELECT TOP (@Top) a.PrimeiroNome, a.UltimoNome, COUNT(DISTINCT ef.IdFilme) AS QuantidadeFilmes
            FROM dbo.Atores AS a
            INNER JOIN dbo.ElencoFilme AS ef ON ef.IdAtor = a.Id
            GROUP BY a.Id, a.PrimeiroNome, a.UltimoNome
            ORDER BY QuantidadeFilmes DESC, a.PrimeiroNome, a.UltimoNome, a.Id;
            """, new { Top = ParametrosConsulta.ValidarTop(top) }, cancellationToken);

    /// <inheritdoc />
    public Task<IReadOnlyList<ParticipacaoGenero>> ParticipacaoDosGenerosAsync(CancellationToken cancellationToken = default) =>
        ConsultarAsync<ParticipacaoGenero>(
            """
            SELECT g.Genero,
                   COUNT(fg.IdFilme) AS QuantidadeFilmes,
                   CAST(ROUND(100.0 * COUNT(fg.IdFilme) / SUM(COUNT(fg.IdFilme)) OVER (), 2) AS DECIMAL(5, 2)) AS Percentual
            FROM dbo.Generos AS g
            INNER JOIN dbo.FilmesGenero AS fg ON fg.IdGenero = g.Id
            GROUP BY g.Id, g.Genero
            ORDER BY QuantidadeFilmes DESC, g.Genero, g.Id;
            """, null, cancellationToken);

    /// <inheritdoc />
    public Task<IReadOnlyList<DuracaoPorDecada>> DuracaoPorDecadaAsync(CancellationToken cancellationToken = default) =>
        ConsultarAsync<DuracaoPorDecada>(
            """
            SELECT (f.Ano / 10) * 10 AS Decada,
                   COUNT(*) AS Quantidade,
                   CAST(AVG(CAST(f.Duracao AS DECIMAL(9, 2))) AS DECIMAL(6, 2)) AS DuracaoMedia,
                   MIN(f.Duracao) AS MenorDuracao,
                   MAX(f.Duracao) AS MaiorDuracao
            FROM dbo.Filmes AS f
            GROUP BY (f.Ano / 10) * 10
            ORDER BY Decada;
            """, null, cancellationToken);

    /// <inheritdoc />
    public Task<IReadOnlyList<FilmeSemGenero>> FilmesSemGeneroAsync(CancellationToken cancellationToken = default) =>
        ConsultarAsync<FilmeSemGenero>(
            """
            SELECT f.Id, f.Nome, f.Ano
            FROM dbo.Filmes AS f
            WHERE NOT EXISTS (SELECT 1 FROM dbo.FilmesGenero AS fg WHERE fg.IdFilme = f.Id)
            ORDER BY f.Nome, f.Id;
            """, null, cancellationToken);

    private async Task<IReadOnlyList<T>> ConsultarAsync<T>(string sql, object? parametros, CancellationToken cancellationToken)
    {
        await using var conexao = new SqlConnection(_connectionString);
        var comando = new CommandDefinition(sql, parametros, cancellationToken: cancellationToken);
        var linhas = await conexao.QueryAsync<T>(comando).ConfigureAwait(false);
        return linhas.AsList();
    }
}
