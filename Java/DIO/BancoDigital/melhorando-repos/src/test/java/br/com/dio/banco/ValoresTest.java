package br.com.dio.banco;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ValoresTest {

    @Test
    void dinheiroSomaSemErroDeArredondamento() {
        Dinheiro soma = Dinheiro.de("0.10").mais(Dinheiro.de("0.20"));
        assertEquals(Dinheiro.de("0.30"), soma);
        assertEquals(new Dinheiro(-5), Dinheiro.de("0.25").menos(Dinheiro.de("0.30")));
        assertEquals(new Dinheiro(-30), soma.negado());
    }

    @Test
    void dinheiroRecusaMaisDeDuasCasas() {
        var erro = assertThrows(OperacaoInvalidaException.class, () -> Dinheiro.de("1.005"));
        assertEquals("valor com mais de duas casas decimais: 1.005", erro.getMessage());
    }

    @Test
    void dinheiroAplicaTaxaComArredondamentoDoBanqueiro() {
        assertEquals(new Dinheiro(2), new Dinheiro(250).vezes(new BigDecimal("0.01")));
        assertEquals(new Dinheiro(4), new Dinheiro(350).vezes(new BigDecimal("0.01")));
    }

    @Test
    void dinheiroComparaSinaisEFormataEmReais() {
        assertTrue(Dinheiro.de("0.01").positivo());
        assertFalse(Dinheiro.ZERO.positivo());
        assertTrue(new Dinheiro(-1).negativo());
        assertFalse(Dinheiro.ZERO.negativo());
        assertTrue(Dinheiro.de("2").compareTo(Dinheiro.de("1")) > 0);
        assertEquals("R$ 1.234,56", Dinheiro.de("1234.56").toString());
        assertEquals("-R$ 0,05", new Dinheiro(-5).toString());
    }

    @Test
    void cpfValidoComOuSemMascara() {
        assertEquals("92507985399", new Cpf("925.079.853-99").digitos());
        assertEquals(new Cpf("925 079 853 99"), new Cpf("92507985399"));
        assertEquals("64056224102", new Cpf("64056224102").digitos());
        assertEquals("***.079.853-**", new Cpf("92507985399").mascarado());
        assertEquals("***.079.853-**", new Cpf("92507985399").toString());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "1234567890", "1234567890a", "11111111111", "92507985389", "92507985398"})
    void cpfInvalidoERecusado(String cpf) {
        var erro = assertThrows(OperacaoInvalidaException.class, () -> new Cpf(cpf));
        assertEquals("CPF inválido", erro.getMessage());
    }

    @Test
    void clienteExigeNomeECpf() {
        Cpf cpf = new Cpf("92507985399");
        assertEquals("Ana", new Cliente("  Ana ", cpf).nome());
        assertThrows(OperacaoInvalidaException.class, () -> new Cliente(null, cpf));
        assertThrows(OperacaoInvalidaException.class, () -> new Cliente("   ", cpf));
        var erro = assertThrows(OperacaoInvalidaException.class, () -> new Cliente("Ana", null));
        assertEquals("CPF do cliente é obrigatório", erro.getMessage());
    }
}
