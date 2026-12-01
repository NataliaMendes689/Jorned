using FsCheck.Xunit;

namespace Validacoes.Core.Tests;

public class ListValidationsTests
{
    private static readonly int[] Sample = [5, -1, -8, 9];

    [Fact]
    public void RemoveNegatives_mantem_apenas_positivos_na_ordem_original()
    {
        Assert.Equal([5, 9], ListValidations.RemoveNegatives(Sample));
    }

    [Fact]
    public void RemoveNegatives_descarta_o_zero_porque_zero_nao_e_positivo()
    {
        Assert.Equal([3], ListValidations.RemoveNegatives([0, -2, 3, 0]));
    }

    [Fact]
    public void RemoveStrictlyNegatives_preserva_o_zero()
    {
        Assert.Equal([0, 3, 0], ListValidations.RemoveStrictlyNegatives([0, -2, 3, 0]));
    }

    [Fact]
    public void RemoveNegatives_nao_altera_a_lista_recebida()
    {
        var original = new List<int> { 4, -4 };

        _ = ListValidations.RemoveNegatives(original);

        Assert.Equal([4, -4], original);
    }

    [Fact]
    public void RemoveNegatives_de_lista_vazia_retorna_lista_vazia()
    {
        Assert.Empty(ListValidations.RemoveNegatives([]));
    }

    [Theory]
    [InlineData(9, true)]
    [InlineData(10, false)]
    [InlineData(-8, true)]
    [InlineData(0, false)]
    public void Contains_indica_se_o_numero_esta_na_lista(int value, bool expected)
    {
        Assert.Equal(expected, ListValidations.Contains(Sample, value));
    }

    [Theory]
    [InlineData(2, new[] { 10, 14, 16, 18 })]
    [InlineData(0, new[] { 0, 0, 0, 0 })]
    [InlineData(-1, new[] { -5, -7, -8, -9 })]
    public void MultiplyAll_multiplica_cada_elemento(int factor, int[] expected)
    {
        Assert.Equal(expected, ListValidations.MultiplyAll([5, 7, 8, 9], factor));
    }

    [Fact]
    public void MultiplyAll_lanca_overflow_em_vez_de_dar_a_volta_no_int()
    {
        Assert.Throws<OverflowException>(() => ListValidations.MultiplyAll([int.MaxValue], 2));
    }

    [Fact]
    public void Max_retorna_9_e_Min_retorna_menos_8()
    {
        Assert.Equal(9, ListValidations.Max(Sample));
        Assert.Equal(-8, ListValidations.Min(Sample));
    }

    [Fact]
    public void Max_e_Min_de_um_unico_elemento_retornam_ele_mesmo()
    {
        Assert.Equal(-3, ListValidations.Max([-3]));
        Assert.Equal(-3, ListValidations.Min([-3]));
    }

    [Fact]
    public void Max_e_Min_funcionam_com_extremos_do_int()
    {
        int[] extremes = [int.MinValue, 0, int.MaxValue];
        Assert.Equal(int.MaxValue, ListValidations.Max(extremes));
        Assert.Equal(int.MinValue, ListValidations.Min(extremes));
    }

    [Fact]
    public void Max_e_Min_de_lista_vazia_lancam_ArgumentException_com_mensagem_clara()
    {
        var max = Assert.Throws<ArgumentException>(() => ListValidations.Max([]));
        var min = Assert.Throws<ArgumentException>(() => ListValidations.Min([]));
        Assert.Equal("numbers", max.ParamName);
        Assert.Equal("numbers", min.ParamName);
        Assert.StartsWith("A lista precisa ter ao menos um elemento.", max.Message, StringComparison.Ordinal);
    }

    public static TheoryData<Action> OperacoesComListaNula()
    {
        IEnumerable<int> nula = null!;
        return new TheoryData<Action>
        {
            () => ListValidations.RemoveNegatives(nula),
            () => ListValidations.RemoveStrictlyNegatives(nula),
            () => ListValidations.Contains(nula, 1),
            () => ListValidations.MultiplyAll(nula, 2),
            () => ListValidations.Max(nula),
            () => ListValidations.Min(nula),
        };
    }

    [Theory]
    [MemberData(nameof(OperacoesComListaNula))]
    public void Todas_as_operacoes_rejeitam_lista_nula_pelo_nome_do_parametro_publico(Action operacao)
    {
        var erro = Assert.Throws<ArgumentNullException>(operacao);
        Assert.Equal("numbers", erro.ParamName);
    }

    [Fact]
    public void Operacoes_aceitam_sequencias_preguicosas_e_as_enumeram_uma_unica_vez()
    {
        var enumerations = 0;
        IEnumerable<int> Source()
        {
            enumerations++;
            yield return 3;
            yield return -1;
            yield return 7;
        }

        Assert.Equal(7, ListValidations.Max(Source()));
        Assert.Equal(1, enumerations);
    }

    [Property]
    public bool RemoveNegatives_nunca_retorna_numero_menor_ou_igual_a_zero(int[] numbers)
        => ListValidations.RemoveNegatives(numbers).All(n => n > 0);

    [Property]
    public bool RemoveNegatives_preserva_todos_os_positivos_na_ordem(int[] numbers)
        => ListValidations.RemoveNegatives(numbers).SequenceEqual(numbers.Where(n => n > 0));

    [Property]
    public bool Max_e_maior_ou_igual_a_todos_e_pertence_a_lista(FsCheck.NonEmptyArray<int> input)
    {
        var numbers = input.Get;
        var max = ListValidations.Max(numbers);
        return numbers.All(n => max >= n) && numbers.Contains(max);
    }

    [Property]
    public bool Min_e_menor_ou_igual_a_todos_e_pertence_a_lista(FsCheck.NonEmptyArray<int> input)
    {
        var numbers = input.Get;
        var min = ListValidations.Min(numbers);
        return numbers.All(n => min <= n) && numbers.Contains(min);
    }

    [Property]
    public bool MultiplyAll_por_k_e_reversivel_quando_nao_ha_overflow(short[] values, FsCheck.NonZeroInt factor)
    {
        var k = factor.Get % 1000;
        if (k == 0)
        {
            return true;
        }

        var numbers = values.Select(v => (int)v).ToArray();
        return ListValidations.MultiplyAll(numbers, k).Select(n => n / k).SequenceEqual(numbers);
    }

    [Property]
    public bool Contains_concorda_com_a_definicao_de_pertinencia(int[] numbers, int value)
        => ListValidations.Contains(numbers, value) == numbers.Any(n => n == value);
}
