using FilmesAnalytics.Domain;
using FilmesAnalytics.Infrastructure;

namespace FilmesAnalytics.Cli;

/// <summary>Opções informadas na linha de comando, com os valores padrão do desafio oficial.</summary>
public sealed record OpcoesConsulta(
    int Ano = 1997,
    int AnoApos = 2000,
    string Titulo = "De Volta para o Futuro",
    string Genero = "Mistério",
    int DuracaoMinima = 100,
    int DuracaoMaxima = 150,
    int Top = 5);

/// <summary>Consulta numerada disponível no CLI.</summary>
public sealed record ConsultaCatalogada(
    int Numero,
    string Descricao,
    Func<IFilmesQueries, OpcoesConsulta, CancellationToken, Task<TabelaResultado>> Executar);

/// <summary>Catálogo das 12 consultas do desafio e das 5 consultas analíticas extras.</summary>
public static class CatalogoConsultas
{
    private static readonly string[] ColunasFilme = ["Nome", "Ano", "Duracao"];
    private static readonly string[] ColunasAtor = ["Id", "PrimeiroNome", "UltimoNome", "Genero"];
    private static readonly string[] ColunasGenero = ["Nome", "Genero"];

    /// <summary>Todas as consultas, indexadas pelo número.</summary>
    public static IReadOnlyList<ConsultaCatalogada> Todas { get; } =
    [
        new(1, "Nome e ano dos filmes", async (q, _, ct) =>
            TabelaResultado.De(await q.ListarNomeEAnoAsync(ct), ["Nome", "Ano"], f => [f.Nome, f.Ano])),
        new(2, "Filmes ordenados por ano crescente", async (q, _, ct) =>
            Filmes(await q.ListarPorAnoAsync(ct))),
        new(3, "Busca por título (--titulo)", async (q, o, ct) =>
            Filmes(await q.BuscarPorTituloAsync(o.Titulo, ct))),
        new(4, "Filmes lançados no ano (--ano)", async (q, o, ct) =>
            Filmes(await q.ListarLancadosEmAsync(o.Ano, ct))),
        new(5, "Filmes lançados após o ano (--apos)", async (q, o, ct) =>
            Filmes(await q.ListarLancadosAposAsync(o.AnoApos, ct))),
        new(6, "Filmes por faixa de duração (--min, --max)", async (q, o, ct) =>
            Filmes(await q.ListarPorFaixaDeDuracaoAsync(o.DuracaoMinima, o.DuracaoMaxima, ct))),
        new(7, "Quantidade de filmes por ano", async (q, _, ct) =>
            TabelaResultado.De(await q.ContarPorAnoAsync(ct), ["Ano", "Quantidade"], r => [r.Ano, r.Quantidade])),
        new(8, "Atores do gênero masculino", async (q, _, ct) =>
            Atores(await q.ListarAtoresAsync(ct))),
        new(9, "Atrizes ordenadas pelo primeiro nome", async (q, _, ct) =>
            Atores(await q.ListarAtrizesAsync(ct))),
        new(10, "Nome do filme e gênero", async (q, _, ct) =>
            Generos(await q.ListarFilmesEGenerosAsync(ct))),
        new(11, "Filmes de um gênero (--genero)", async (q, o, ct) =>
            Generos(await q.ListarFilmesDoGeneroAsync(o.Genero, ct))),
        new(12, "Filme, atores e papel", async (q, _, ct) =>
            TabelaResultado.De(await q.ListarElencoAsync(ct), ["Nome", "PrimeiroNome", "UltimoNome", "Papel"],
                r => [r.Nome, r.PrimeiroNome, r.UltimoNome, r.Papel])),
        new(13, "Ranking de duração dentro de cada ano", async (q, _, ct) =>
            TabelaResultado.De(await q.RankingDuracaoPorAnoAsync(ct), ["Ano", "Nome", "Duracao", "Posicao"],
                r => [r.Ano, r.Nome, r.Duracao, r.Posicao])),
        new(14, "Atores com mais filmes (--top)", async (q, o, ct) =>
            TabelaResultado.De(await q.AtoresComMaisFilmesAsync(o.Top, ct), ["PrimeiroNome", "UltimoNome", "QuantidadeFilmes"],
                r => [r.PrimeiroNome, r.UltimoNome, r.QuantidadeFilmes])),
        new(15, "Participação percentual dos gêneros", async (q, _, ct) =>
            TabelaResultado.De(await q.ParticipacaoDosGenerosAsync(ct), ["Genero", "QuantidadeFilmes", "Percentual"],
                r => [r.Genero, r.QuantidadeFilmes, r.Percentual])),
        new(16, "Duração por década", async (q, _, ct) =>
            TabelaResultado.De(await q.DuracaoPorDecadaAsync(ct), ["Decada", "Quantidade", "DuracaoMedia", "MenorDuracao", "MaiorDuracao"],
                r => [r.Decada, r.Quantidade, r.DuracaoMedia, r.MenorDuracao, r.MaiorDuracao])),
        new(17, "Filmes sem gênero cadastrado", async (q, _, ct) =>
            TabelaResultado.De(await q.FilmesSemGeneroAsync(ct), ["Id", "Nome", "Ano"], r => [r.Id, r.Nome, r.Ano])),
    ];

    /// <summary>Busca a consulta pelo número ou retorna <see langword="null"/>.</summary>
    public static ConsultaCatalogada? Obter(int numero) => Todas.FirstOrDefault(c => c.Numero == numero);

    private static TabelaResultado Filmes(IEnumerable<Filme> filmes) =>
        TabelaResultado.De(filmes, ColunasFilme, f => [f.Nome, f.Ano, f.Duracao]);

    private static TabelaResultado Atores(IEnumerable<Ator> atores) =>
        TabelaResultado.De(atores, ColunasAtor, a => [a.Id, a.PrimeiroNome, a.UltimoNome, a.Genero]);

    private static TabelaResultado Generos(IEnumerable<FilmeGenero> linhas) =>
        TabelaResultado.De(linhas, ColunasGenero, r => [r.Nome, r.Genero]);
}
