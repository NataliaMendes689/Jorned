using FilmesAnalytics.Cli;
using FilmesAnalytics.Domain;
using FilmesAnalytics.Infrastructure;
using Xunit;

namespace FilmesAnalytics.Tests;

/// <summary>Testes de lógica pura: formatador de tabela, validação, divisão de lotes e argumentos do CLI.</summary>
public sealed class UnitariosTests
{
    [Fact]
    public void Formatador_alinha_texto_a_esquerda_e_numeros_a_direita()
    {
        var tabela = new TabelaResultado(["Nome", "Ano"], [["Titanic", "1997"], ["Avatar", "2009"]]);

        var texto = FormatadorTabela.Formatar(tabela);

        Assert.Equal(
            string.Join(Environment.NewLine, "Nome    |  Ano", "--------+-----", "Titanic | 1997", "Avatar  | 2009", "(2 linhas)"),
            texto);
    }

    [Fact]
    public void Formatador_usa_largura_do_cabecalho_e_singular_para_uma_linha()
    {
        var tabela = new TabelaResultado(["Quantidade"], [["4"]]);

        var linhas = FormatadorTabela.Formatar(tabela).Split(Environment.NewLine);

        Assert.Equal(["Quantidade", "----------", "         4", "(1 linha)"], linhas);
    }

    [Fact]
    public void Formatador_aceita_tabela_vazia()
    {
        var texto = FormatadorTabela.Formatar(new TabelaResultado(["Nome", "Genero"], []));

        Assert.EndsWith("(0 linhas)", texto);
        Assert.StartsWith("Nome | Genero", texto);
    }

    [Fact]
    public void Formatador_rejeita_linha_com_quantidade_de_colunas_diferente()
    {
        var tabela = new TabelaResultado(["Nome", "Ano"], [["Titanic"]]);

        Assert.Throws<ArgumentException>(() => FormatadorTabela.Formatar(tabela));
    }

    [Fact]
    public void TabelaResultado_formata_decimais_com_cultura_invariante()
    {
        var tabela = TabelaResultado.De([new ParticipacaoGenero("Drama", 4, 21.05m)], ["Genero", "QuantidadeFilmes", "Percentual"],
            r => [r.Genero, r.QuantidadeFilmes, r.Percentual]);

        Assert.Equal(["Drama", "4", "21.05"], tabela.Linhas[0]);
    }

    [Theory]
    [InlineData(1887)]
    [InlineData(2101)]
    public void ValidarAno_rejeita_anos_fora_do_intervalo(int ano) =>
        Assert.Throws<ArgumentOutOfRangeException>(() => ParametrosConsulta.ValidarAno(ano));

    [Theory]
    [InlineData(null)]
    [InlineData("")]
    [InlineData("   ")]
    public void ValidarTexto_rejeita_vazio(string? valor) =>
        Assert.Throws<ArgumentException>(() => ParametrosConsulta.ValidarTexto(valor, 20, "genero"));

    [Fact]
    public void ValidarTexto_remove_espacos_e_respeita_limite()
    {
        Assert.Equal("Drama", ParametrosConsulta.ValidarTexto("  Drama ", 20, "genero"));
        Assert.Throws<ArgumentException>(() => ParametrosConsulta.ValidarTexto(new string('a', 51), 50, "titulo"));
    }

    [Theory]
    [InlineData(-1, 10)]
    [InlineData(100, 100)]
    [InlineData(150, 100)]
    public void ValidarFaixaDuracao_rejeita_faixas_invalidas(int minimo, int maximo) =>
        Assert.ThrowsAny<ArgumentException>(() => ParametrosConsulta.ValidarFaixaDuracao(minimo, maximo));

    [Theory]
    [InlineData(0)]
    [InlineData(101)]
    public void ValidarTop_rejeita_fora_de_1_a_100(int top) =>
        Assert.Throws<ArgumentOutOfRangeException>(() => ParametrosConsulta.ValidarTop(top));

    [Fact]
    public void DividirEmLotes_separa_nas_linhas_GO_e_ignora_lotes_vazios()
    {
        var lotes = SqlScripts.DividirEmLotes("CREATE TABLE t (GOAL INT)\r\nGO\r\nGO\r\n  go  \nSELECT 1\nGO");

        Assert.Equal(["CREATE TABLE t (GOAL INT)", "SELECT 1"], lotes);
    }

    [Fact]
    public void Scripts_versionados_sao_aplicados_em_ordem()
    {
        Assert.Equal(["V001__create_schema.sql", "V002__seed.sql", "V003__indexes.sql"], SqlScripts.ListarVersionados());
    }

    [Fact]
    public void Catalogo_tem_dezessete_consultas_numeradas_em_sequencia()
    {
        Assert.Equal(Enumerable.Range(1, 17), CatalogoConsultas.Todas.Select(c => c.Numero));
        Assert.Null(CatalogoConsultas.Obter(18));
    }

    [Fact]
    public void ArgumentosCli_interpreta_numero_e_opcoes()
    {
        var comando = ArgumentosCli.Interpretar(["11", "--genero", "Drama", "--top", "3"]);

        Assert.Equal("consultar", comando.Acao);
        Assert.Equal(11, comando.Numero);
        Assert.Equal("Drama", comando.Opcoes.Genero);
        Assert.Equal(3, comando.Opcoes.Top);
        Assert.Equal(1997, comando.Opcoes.Ano);
    }

    [Theory]
    [InlineData("abc")]
    [InlineData("4", "--ano")]
    [InlineData("4", "--ano", "mil")]
    [InlineData("4", "--desconhecida", "1")]
    public void ArgumentosCli_rejeita_entradas_invalidas(params string[] args) =>
        Assert.Throws<ArgumentException>(() => ArgumentosCli.Interpretar(args));

    [Fact]
    public void ArgumentosCli_sem_argumentos_lista_as_consultas() =>
        Assert.Equal("listar", ArgumentosCli.Interpretar([]).Acao);
}
