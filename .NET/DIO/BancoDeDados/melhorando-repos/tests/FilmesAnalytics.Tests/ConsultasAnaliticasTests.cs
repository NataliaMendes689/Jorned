using FilmesAnalytics.Domain;
using FilmesAnalytics.Infrastructure;
using Xunit;

namespace FilmesAnalytics.Tests;

/// <summary>Testes de integração das consultas analíticas extras (13 a 17) e da validação de parâmetros.</summary>
[Collection(SqlServerCollection.Nome)]
public sealed class ConsultasAnaliticasTests(SqlServerFixture fixture)
{
    private readonly FilmesQueries _consultas = new(fixture.ConexaoVersionada);

    [Fact]
    public async Task Ranking_de_duracao_reinicia_a_posicao_em_cada_ano()
    {
        var resultado = await _consultas.RankingDuracaoPorAnoAsync();

        Assert.Equal(28, resultado.Count);
        Assert.Equal(
            [
                new RankingDuracao(1997, "Titanic", 194, 1),
                new RankingDuracao(1997, "Boogie Nights - Prazer Sem Limites", 155, 2),
                new RankingDuracao(1997, "Princesa Mononoke", 134, 3),
                new RankingDuracao(1997, "Gênio Indomável", 126, 4),
            ],
            resultado.Where(r => r.Ano == 1997));
        Assert.Equal(22, resultado.Count(r => r.Posicao == 1));
    }

    [Fact]
    public async Task Atores_com_mais_filmes_coloca_quem_tem_dois_filmes_primeiro()
    {
        var resultado = await _consultas.AtoresComMaisFilmesAsync(3);

        Assert.Equal(
            [
                new AtorFilmes("Kevin", "Spacey", 2),
                new AtorFilmes("Christian", "Bale", 1),
                new AtorFilmes("Claire", "Danes", 1),
            ],
            resultado);
    }

    [Fact]
    public async Task Participacao_dos_generos_calcula_percentual_sobre_dezenove_vinculos()
    {
        var resultado = await _consultas.ParticipacaoDosGenerosAsync();

        Assert.Equal(12, resultado.Count);
        Assert.Equal(new ParticipacaoGenero("Drama", 4, 21.05m), resultado[0]);
        Assert.Equal(new ParticipacaoGenero("Mistério", 3, 15.79m), resultado[1]);
        Assert.Equal(19, resultado.Sum(r => r.QuantidadeFilmes));
        Assert.DoesNotContain(resultado, r => r.Genero == "Biografia");
    }

    [Fact]
    public async Task Duracao_por_decada_agrega_media_minimo_e_maximo()
    {
        var resultado = await _consultas.DuracaoPorDecadaAsync();

        Assert.Equal(
            [
                new DuracaoPorDecada(1950, 2, 167.50m, 128, 207),
                new DuracaoPorDecada(1960, 2, 158.00m, 100, 216),
                new DuracaoPorDecada(1970, 4, 128.75m, 93, 183),
                new DuracaoPorDecada(1980, 4, 132.50m, 116, 160),
                new DuracaoPorDecada(1990, 10, 141.00m, 94, 194),
                new DuracaoPorDecada(2000, 6, 128.00m, 113, 162),
            ],
            resultado);
    }

    [Fact]
    public async Task Filmes_sem_genero_aponta_os_nove_cadastros_incompletos()
    {
        var resultado = await _consultas.FilmesSemGeneroAsync();

        Assert.Equal([5, 24, 10, 9, 25, 20, 16, 19, 15], resultado.Select(f => f.Id));
    }

    [Fact]
    public async Task Parametros_invalidos_sao_rejeitados_antes_de_consultar()
    {
        var semBanco = new FilmesQueries("Server=127.0.0.1,1;Connect Timeout=1");

        await Assert.ThrowsAsync<ArgumentOutOfRangeException>(() => semBanco.ListarLancadosEmAsync(1500));
        await Assert.ThrowsAsync<ArgumentOutOfRangeException>(() => semBanco.ListarLancadosAposAsync(3000));
        await Assert.ThrowsAsync<ArgumentException>(() => semBanco.BuscarPorTituloAsync("   "));
        await Assert.ThrowsAsync<ArgumentException>(() => semBanco.ListarFilmesDoGeneroAsync(new string('x', 21)));
        await Assert.ThrowsAsync<ArgumentException>(() => semBanco.ListarPorFaixaDeDuracaoAsync(150, 100));
        await Assert.ThrowsAsync<ArgumentOutOfRangeException>(() => semBanco.AtoresComMaisFilmesAsync(0));
    }

    [Fact]
    public async Task Cancelamento_interrompe_a_consulta()
    {
        using var cancelamento = new CancellationTokenSource();
        await cancelamento.CancelAsync();

        await Assert.ThrowsAnyAsync<OperationCanceledException>(() => _consultas.ListarElencoAsync(cancelamento.Token));
    }
}
