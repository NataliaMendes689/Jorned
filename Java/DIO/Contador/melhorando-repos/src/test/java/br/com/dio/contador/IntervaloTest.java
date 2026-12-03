package br.com.dio.contador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class IntervaloTest {

    @Test
    void exemploDoEnunciadoContaDeUmAtehADiferenca() throws Exception {
        List<Long> impressos = new ArrayList<>();
        Intervalo.de(12, 30).contar(impressos::add);
        assertEquals(18, impressos.size());
        assertEquals(1L, impressos.get(0));
        assertEquals(18L, impressos.get(17));
    }

    @ParameterizedTest
    @CsvSource({"5,5,0", "-3,2,5", "0,1,1", "-100000,0,100000"})
    void quantidadeEhADiferenca(int primeiro, int segundo, long esperado) throws Exception {
        assertEquals(esperado, Intervalo.de(primeiro, segundo).quantidade());
    }

    @Test
    void primeiroMaiorQueSegundoEhInvalido() {
        var e = assertThrows(ParametrosInvalidosException.class, () -> Intervalo.de(30, 12));
        assertEquals("O segundo parâmetro deve ser maior que o primeiro", e.getMessage());
    }

    @Test
    void extremosNaoEstouramMasPassamDoLimite() {
        var e = assertThrows(ParametrosInvalidosException.class,
                () -> Intervalo.de(Integer.MIN_VALUE, Integer.MAX_VALUE));
        assertTrue(e.getMessage().contains("4294967295"));
        assertThrows(ParametrosInvalidosException.class, () -> Intervalo.de(0, 100_001));
    }

    @ParameterizedTest
    @CsvSource({"' 42 ',42", "-7,-7", "+3,3"})
    void inteiroValido(String texto, int esperado) throws Exception {
        assertEquals(esperado, Parametros.inteiro("primeiro", texto));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "dez", "1.5", "99999999999"})
    void inteiroInvalido(String texto) {
        var e = assertThrows(ParametrosInvalidosException.class, () -> Parametros.inteiro("segundo", texto));
        assertTrue(e.getMessage().startsWith("O segundo parâmetro"));
    }
}
