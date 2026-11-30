using FilmesAnalytics.Domain;
using FilmesAnalytics.Infrastructure;
using Microsoft.Data.SqlClient;
using Xunit;

namespace FilmesAnalytics.Tests;

/// <summary>Testes de integração das consultas melhoradas sobre o banco criado pelos scripts versionados.</summary>
[Collection(SqlServerCollection.Nome)]
public sealed class FilmesQueriesTests(SqlServerFixture fixture)
{
    private readonly FilmesQueries _consultas = new(fixture.ConexaoVersionada);

    private static Filme ComoFilme((int Id, string Nome, int Ano, int Duracao) f) => new(f.Nome, f.Ano, f.Duracao);

    [Fact]
    public async Task Consulta01_retorna_nome_e_ano_na_ordem_de_cadastro()
    {
        var resultado = await _consultas.ListarNomeEAnoAsync();

        Assert.Equal(DadosOficiais.Filmes.Select(f => new FilmeAno(f.Nome, f.Ano)), resultado);
    }

    [Fact]
    public async Task Consulta02_ordena_por_ano_com_desempate_pelo_id()
    {
        var resultado = await _consultas.ListarPorAnoAsync();

        var esperado = DadosOficiais.Filmes.OrderBy(f => f.Ano).ThenBy(f => f.Id).Select(ComoFilme);
        Assert.Equal(esperado, resultado);
        Assert.Equal(new Filme("Os Sete Samurais", 1954, 207), resultado[0]);
        Assert.Equal(new Filme("Os Suspeitos", 1995, 106), resultado[13]);
    }

    [Theory]
    [InlineData("De Volta para o Futuro")]
    [InlineData("de volta para o futuro")]
    [InlineData("  DE VOLTA PARA O FUTURO  ")]
    public async Task Consulta03_busca_titulo_sem_diferenciar_maiusculas(string titulo)
    {
        var resultado = await _consultas.BuscarPorTituloAsync(titulo);

        Assert.Equal([new Filme("De Volta para o Futuro", 1985, 116)], resultado);
    }

    [Fact]
    public async Task Consulta03_busca_titulo_sem_diferenciar_acentos()
    {
        var resultado = await _consultas.BuscarPorTituloAsync("genio indomavel");

        Assert.Equal([new Filme("Gênio Indomável", 1997, 126)], resultado);
    }

    [Fact]
    public async Task Consulta04_retorna_os_quatro_filmes_de_1997()
    {
        var resultado = await _consultas.ListarLancadosEmAsync(1997);

        Assert.Equal(
            [
                new Filme("Boogie Nights - Prazer Sem Limites", 1997, 155),
                new Filme("Princesa Mononoke", 1997, 134),
                new Filme("Titanic", 1997, 194),
                new Filme("Gênio Indomável", 1997, 126),
            ],
            resultado);
    }

    [Fact]
    public async Task Consulta05_retorna_os_seis_filmes_apos_2000()
    {
        var resultado = await _consultas.ListarLancadosAposAsync(2000);

        Assert.Equal(
            [
                new Filme("O Grande Truque", 2006, 130),
                new Filme("Donnie Darko", 2001, 113),
                new Filme("Quem Quer Ser um Milionário?", 2008, 120),
                new Filme("Uma Vida sem Limites", 2004, 118),
                new Filme("Avatar", 2009, 162),
                new Filme("A Viagem de Chihiro", 2001, 125),
            ],
            resultado);
    }

    [Fact]
    public async Task Consulta06_filtra_faixa_exclusiva_e_ordena_por_duracao()
    {
        var resultado = await _consultas.ListarPorFaixaDeDuracaoAsync(100, 150);

        var esperado = DadosOficiais.Filmes.Where(f => f.Duracao is > 100 and < 150)
            .OrderBy(f => f.Duracao).ThenBy(f => f.Id).Select(ComoFilme);
        Assert.Equal(esperado, resultado);
        Assert.Equal(16, resultado.Count);
        Assert.DoesNotContain(resultado, f => f.Nome == "Os Inocentes");
    }

    [Fact]
    public async Task Consulta07_conta_por_ano_ordenando_pela_quantidade_decrescente()
    {
        var resultado = await _consultas.ContarPorAnoAsync();

        var esperado = DadosOficiais.Filmes.GroupBy(f => f.Ano)
            .Select(g => new QuantidadePorAno(g.Key, g.Count()))
            .OrderByDescending(r => r.Quantidade).ThenBy(r => r.Ano);
        Assert.Equal(esperado, resultado);
        Assert.Equal(new QuantidadePorAno(1997, 4), resultado[0]);
        Assert.Equal([1995, 1999, 2001], resultado.Skip(1).Take(3).Select(r => r.Ano));
        Assert.Equal(22, resultado.Count);
    }

    [Fact]
    public async Task Consulta08_retorna_dezesseis_atores_masculinos()
    {
        var resultado = await _consultas.ListarAtoresAsync();

        Assert.Equal(16, resultado.Count);
        Assert.All(resultado, a => Assert.Equal("M", a.Genero));
        Assert.Equal(new Ator(1, "James", "Stewart", "M"), resultado[0]);
        Assert.Equal(new Ator(22, "David", "Aston", "M"), resultado[^1]);
        Assert.Equal(resultado.OrderBy(a => a.Id), resultado);
    }

    [Fact]
    public async Task Consulta09_retorna_atrizes_ordenadas_pelo_primeiro_nome()
    {
        var resultado = await _consultas.ListarAtrizesAsync();

        Assert.Equal(
            [
                new Ator(23, "Ali", "Astin", "F"),
                new Ator(11, "Claire", "Danes", "F"),
                new Ator(2, "Deborah", "Kerr", "F"),
                new Ator(14, "Kate", "Winslet", "F"),
                new Ator(19, "Maggie", "Gyllenhaal", "F"),
                new Ator(21, "Sigourney", "Weaver", "F"),
            ],
            resultado);
    }

    [Fact]
    public async Task Consulta10_retorna_filmes_e_generos_na_ordem_da_imagem()
    {
        var resultado = await _consultas.ListarFilmesEGenerosAsync();

        Assert.Equal(19, resultado.Count);
        Assert.Equal(new FilmeGenero("Aliens, O Resgate", "Ação"), resultado[0]);
        Assert.Equal(new FilmeGenero("De Olhos Bem Fechados", "Mistério"), resultado[13]);
        Assert.Equal(new FilmeGenero("O Franco Atirador", "Guerra"), resultado[^1]);
    }

    [Theory]
    [InlineData("Mistério")]
    [InlineData("misterio")]
    [InlineData("MISTÉRIO")]
    public async Task Consulta11_filtra_genero_sem_diferenciar_acentos_e_maiusculas(string genero)
    {
        var resultado = await _consultas.ListarFilmesDoGeneroAsync(genero);

        Assert.Equal(
            [
                new FilmeGenero("De Olhos Bem Fechados", "Mistério"),
                new FilmeGenero("A Viagem de Chihiro", "Mistério"),
                new FilmeGenero("Um Corpo que Cai", "Mistério"),
            ],
            resultado);
    }

    [Fact]
    public async Task Consulta12_retorna_elenco_com_papel()
    {
        var resultado = await _consultas.ListarElencoAsync();

        Assert.Equal(21, resultado.Count);
        Assert.Equal(new FilmeElenco("Um Corpo que Cai", "James", "Stewart", "John Scottie Ferguson"), resultado[0]);
        Assert.Equal(new FilmeElenco("Amargo pesadelo", "Jon", "Voight", "Ed"), resultado[13]);
        Assert.Equal(new FilmeElenco("O Grande Truque", "Christian", "Bale", "Alfred Borden"), resultado[^1]);
    }

    [Fact]
    public async Task Consultas_melhoradas_retornam_o_mesmo_no_banco_do_script_oficial()
    {
        var oficial = new FilmesQueries(fixture.ConexaoOficial);

        Assert.Equal(await oficial.ListarPorAnoAsync(), await _consultas.ListarPorAnoAsync());
        Assert.Equal(await oficial.ListarFilmesEGenerosAsync(), await _consultas.ListarFilmesEGenerosAsync());
        Assert.Equal(await oficial.ListarElencoAsync(), await _consultas.ListarElencoAsync());
    }

    [Fact]
    public async Task Scripts_versionados_sao_idempotentes()
    {
        await SqlScripts.AplicarAsync(fixture.ConexaoServidor, SqlServerFixture.BancoVersionado);

        await using var conexao = new SqlConnection(fixture.ConexaoVersionada);
        await conexao.OpenAsync();
        await using var comando = new SqlCommand(
            """
            SELECT (SELECT COUNT(*) FROM dbo.Filmes), (SELECT COUNT(*) FROM dbo.Atores), (SELECT COUNT(*) FROM dbo.Generos),
                   (SELECT COUNT(*) FROM dbo.ElencoFilme), (SELECT COUNT(*) FROM dbo.FilmesGenero),
                   (SELECT COUNT(*) FROM sys.indexes WHERE name LIKE 'IX[_]%' AND OBJECTPROPERTY(object_id, 'IsUserTable') = 1)
            """, conexao);
        await using var leitor = await comando.ExecuteReaderAsync();
        Assert.True(await leitor.ReadAsync());
        Assert.Equal([28, 22, 13, 21, 19, 5], Enumerable.Range(0, 6).Select(leitor.GetInt32));
    }
}
