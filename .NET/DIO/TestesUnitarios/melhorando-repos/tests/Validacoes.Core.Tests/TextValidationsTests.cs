using FsCheck.Xunit;

namespace Validacoes.Core.Tests;

public class TextValidationsTests
{
    private const string Frase = "Esse é um texto qualquer";

    [Theory]
    [InlineData("qualquer", true)]
    [InlineData("teste", false)]
    [InlineData("", true)]
    public void Contains_procura_o_trecho_no_texto(string fragment, bool expected)
    {
        Assert.Equal(expected, TextValidations.Contains(Frase, fragment));
    }

    [Fact]
    public void Contains_e_ordinal_por_padrao_e_diferencia_maiusculas()
    {
        Assert.False(TextValidations.Contains(Frase, "QUALQUER"));
        Assert.True(TextValidations.Contains(Frase, "QUALQUER", StringComparison.OrdinalIgnoreCase));
    }

    [Fact]
    public void Contains_nao_confunde_letra_acentuada_com_letra_sem_acento()
    {
        Assert.False(TextValidations.Contains(Frase, "Esse e um"));
    }

    [Theory]
    [InlineData("procurado", true)]
    [InlineData("texto", false)]
    [InlineData("rado", true)]
    public void EndsWith_verifica_apenas_o_final_do_texto(string suffix, bool expected)
    {
        Assert.Equal(expected, TextValidations.EndsWith("Começo, meio e fim do texto procurado", suffix));
    }

    [Theory]
    [InlineData("Começo, meio e fim do texto procurado", "procurado", true)]
    [InlineData("Começo, meio e fim do texto procurado", "rado", false)]
    [InlineData("Começo, meio e fim do texto procurado", "texto", false)]
    [InlineData("Começo, meio e fim do texto procurado.  ", "procurado.", true)]
    [InlineData("procurado", "procurado", true)]
    [InlineData("texto-procurado", "procurado", true)]
    [InlineData("xprocurado", "procurado", false)]
    [InlineData("-procurado", "procurado", true)]
    public void EndsWithWord_exige_palavra_inteira_no_final(string text, string word, bool expected)
    {
        Assert.Equal(expected, TextValidations.EndsWithWord(text, word));
    }

    [Fact]
    public void EndsWithWord_rejeita_palavra_vazia()
    {
        Assert.Throws<ArgumentException>(() => TextValidations.EndsWithWord("texto", ""));
    }

    public static TheoryData<Action, string> OperacoesComArgumentoNulo()
    {
        string nulo = null!;
        return new TheoryData<Action, string>
        {
            { () => TextValidations.CountCharacters(nulo), "text" },
            { () => TextValidations.Contains(nulo, "a"), "text" },
            { () => TextValidations.Contains("a", nulo), "fragment" },
            { () => TextValidations.EndsWith(nulo, "a"), "text" },
            { () => TextValidations.EndsWith("a", nulo), "suffix" },
            { () => TextValidations.EndsWithWord(nulo, "a"), "text" },
        };
    }

    [Theory]
    [MemberData(nameof(OperacoesComArgumentoNulo))]
    public void Todas_as_operacoes_rejeitam_nulo_pelo_nome_do_parametro_publico(Action operacao, string parametro)
    {
        var erro = Assert.Throws<ArgumentNullException>(operacao);
        Assert.Equal(parametro, erro.ParamName);
    }

    [Theory]
    [InlineData("Matrix", 6)]
    [InlineData("", 0)]
    [InlineData("A\u00e7\u00e3o", 4)]
    [InlineData("\U0001F44D\U0001F3FD", 1)]
    [InlineData("e\u0301", 1)]
    [InlineData("\U0001F1E7\U0001F1F7 ok", 4)]
    public void CountCharacters_conta_o_que_o_leitor_ve(string text, int expected)
    {
        Assert.Equal(expected, TextValidations.CountCharacters(text));
    }

    [Fact]
    public void CountCharacters_difere_de_Length_quando_ha_emoji_ou_acento_combinante()
    {
        const string text = "\U0001F44D\U0001F3FDe\u0301";
        Assert.Equal(6, text.Length);
        Assert.Equal(2, TextValidations.CountCharacters(text));
    }

    [Property]
    public bool CountCharacters_nunca_excede_Length(string text)
        => text is null || TextValidations.CountCharacters(text) <= text.Length;

    [Property]
    public bool EndsWith_e_verdadeiro_para_qualquer_texto_concatenado_ao_sufixo(string prefix, string suffix)
    {
        if (prefix is null || suffix is null)
        {
            return true;
        }

        return TextValidations.EndsWith(prefix + suffix, suffix);
    }

    [Property]
    public bool Contains_e_verdadeiro_para_qualquer_trecho_do_proprio_texto(string text, FsCheck.PositiveInt start)
    {
        if (string.IsNullOrEmpty(text))
        {
            return true;
        }

        var from = start.Get % text.Length;
        return TextValidations.Contains(text, text[from..]);
    }
}
