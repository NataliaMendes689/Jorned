package br.com.dio.contabanco;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

class CamposContaTest {

    @Test
    void exemploDoEnunciado() {
        var conta = new Conta(Campos.numero("1021"), Campos.agencia("067-8"),
                Campos.nome("MARIO ANDRADE"), Campos.saldo("237.48"));
        assertEquals(new Conta(1021, "067-8", "MARIO ANDRADE", new BigDecimal("237.48")), conta);
    }

    @ParameterizedTest
    @CsvSource({"' 1021 ',1021", "7,7", "999999999,999999999"})
    void numeroValido(String texto, int esperado) {
        assertEquals(esperado, Campos.numero(texto));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "10.21", "-5", "1234567890"})
    void numeroInvalido(String texto) {
        assertThrows(EntradaInvalidaException.class, () -> Campos.numero(texto));
    }

    @ParameterizedTest
    @CsvSource({"067-8,067-8", "' 1234-x ',1234-X"})
    void agenciaValida(String texto, String esperado) {
        assertEquals(esperado, Campos.agencia(texto));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0678", "67-8", "067-", "067-88", "abc-d"})
    void agenciaInvalida(String texto) {
        assertThrows(EntradaInvalidaException.class, () -> Campos.agencia(texto));
    }

    @Test
    void nomeTemEspacosNormalizados() {
        assertEquals("MARIO ANDRADE", Campos.nome("  MARIO    ANDRADE "));
        assertThrows(EntradaInvalidaException.class, () -> Campos.nome("   "));
    }

    @ParameterizedTest
    @CsvSource({"237.48,237.48", "'237,48',237.48", "'R$ 10,5',10.5", "0,0"})
    void saldoValido(String texto, String esperado) {
        assertEquals(new BigDecimal(esperado), Campos.saldo(texto));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.234,56", "1,234.56", "-1", "10.999", "abc", ""})
    void saldoInvalido(String texto) {
        assertThrows(EntradaInvalidaException.class, () -> Campos.saldo(texto));
    }

    @Test
    void contaNormalizaSaldoParaDuasCasas() {
        assertEquals(new BigDecimal("10.50"), new Conta(1, "067-8", "A", new BigDecimal("10.5")).saldo());
        assertEquals(new BigDecimal("3.00"), new Conta(1, "067-8", "A", new BigDecimal("3.000")).saldo());
    }

    @Test
    void contaRecusaEstadoInvalido() {
        var saldo = BigDecimal.ONE;
        assertThrows(EntradaInvalidaException.class, () -> new Conta(0, "067-8", "A", saldo));
        assertThrows(EntradaInvalidaException.class, () -> new Conta(1, "678", "A", saldo));
        assertThrows(EntradaInvalidaException.class, () -> new Conta(1, "067-8", " ", saldo));
        assertThrows(EntradaInvalidaException.class, () -> new Conta(1, "067-8", "A", new BigDecimal("-0.01")));
        assertThrows(EntradaInvalidaException.class, () -> new Conta(1, "067-8", "A", new BigDecimal("0.001")));
        assertThrows(NullPointerException.class, () -> new Conta(1, null, "A", saldo));
    }

    @Test
    void mensagemOficialComSaldoEmReais() {
        var conta = new Conta(1021, "067-8", "MARIO ANDRADE", new BigDecimal("1237.48"));
        assertEquals("Olá MARIO ANDRADE, obrigado por criar uma conta em nosso banco, sua agência é 067-8, "
                + "conta 1021 e seu saldo R$ 1.237,48 já está disponível para saque.", Mensagem.boasVindas(conta));
    }
}
