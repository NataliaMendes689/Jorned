using FilmesAnalytics.Domain;

namespace FilmesAnalytics.Infrastructure;

/// <summary>Consultas do desafio (1 a 12) e consultas analíticas extras sobre o banco Filmes.</summary>
public interface IFilmesQueries
{
    /// <summary>1 - Nome e ano de todos os filmes, na ordem de cadastro.</summary>
    Task<IReadOnlyList<FilmeAno>> ListarNomeEAnoAsync(CancellationToken cancellationToken = default);

    /// <summary>2 - Filmes ordenados por ano crescente (desempate pela ordem de cadastro).</summary>
    Task<IReadOnlyList<Filme>> ListarPorAnoAsync(CancellationToken cancellationToken = default);

    /// <summary>3 - Busca por título sem diferenciar maiúsculas nem acentos.</summary>
    Task<IReadOnlyList<Filme>> BuscarPorTituloAsync(string titulo, CancellationToken cancellationToken = default);

    /// <summary>4 - Filmes lançados no ano informado.</summary>
    Task<IReadOnlyList<Filme>> ListarLancadosEmAsync(int ano, CancellationToken cancellationToken = default);

    /// <summary>5 - Filmes lançados depois do ano informado (exclusivo).</summary>
    Task<IReadOnlyList<Filme>> ListarLancadosAposAsync(int ano, CancellationToken cancellationToken = default);

    /// <summary>6 - Filmes com duração estritamente entre os limites, ordenados por duração crescente.</summary>
    Task<IReadOnlyList<Filme>> ListarPorFaixaDeDuracaoAsync(int minimo, int maximo, CancellationToken cancellationToken = default);

    /// <summary>7 - Quantidade de filmes por ano, da maior para a menor quantidade.</summary>
    Task<IReadOnlyList<QuantidadePorAno>> ContarPorAnoAsync(CancellationToken cancellationToken = default);

    /// <summary>8 - Atores do gênero masculino.</summary>
    Task<IReadOnlyList<Ator>> ListarAtoresAsync(CancellationToken cancellationToken = default);

    /// <summary>9 - Atrizes do gênero feminino ordenadas pelo primeiro nome.</summary>
    Task<IReadOnlyList<Ator>> ListarAtrizesAsync(CancellationToken cancellationToken = default);

    /// <summary>10 - Nome do filme e gênero.</summary>
    Task<IReadOnlyList<FilmeGenero>> ListarFilmesEGenerosAsync(CancellationToken cancellationToken = default);

    /// <summary>11 - Filmes de um gênero, sem diferenciar maiúsculas nem acentos.</summary>
    Task<IReadOnlyList<FilmeGenero>> ListarFilmesDoGeneroAsync(string genero, CancellationToken cancellationToken = default);

    /// <summary>12 - Nome do filme, ator e papel.</summary>
    Task<IReadOnlyList<FilmeElenco>> ListarElencoAsync(CancellationToken cancellationToken = default);

    /// <summary>13 - Posição de cada filme por duração dentro do seu ano.</summary>
    Task<IReadOnlyList<RankingDuracao>> RankingDuracaoPorAnoAsync(CancellationToken cancellationToken = default);

    /// <summary>14 - Atores com mais filmes.</summary>
    Task<IReadOnlyList<AtorFilmes>> AtoresComMaisFilmesAsync(int top, CancellationToken cancellationToken = default);

    /// <summary>15 - Participação percentual de cada gênero.</summary>
    Task<IReadOnlyList<ParticipacaoGenero>> ParticipacaoDosGenerosAsync(CancellationToken cancellationToken = default);

    /// <summary>16 - Duração média, mínima e máxima por década.</summary>
    Task<IReadOnlyList<DuracaoPorDecada>> DuracaoPorDecadaAsync(CancellationToken cancellationToken = default);

    /// <summary>17 - Filmes sem gênero cadastrado.</summary>
    Task<IReadOnlyList<FilmeSemGenero>> FilmesSemGeneroAsync(CancellationToken cancellationToken = default);
}
