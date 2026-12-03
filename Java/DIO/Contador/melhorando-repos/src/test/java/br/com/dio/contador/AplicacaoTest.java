package br.com.dio.contador;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.Reader;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class AplicacaoTest {

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final ByteArrayOutputStream err = new ByteArrayOutputStream();

    private int rodar(Reader digitado, String... args) {
        return Aplicacao.executar(args, new BufferedReader(digitado),
                new PrintStream(out, true, StandardCharsets.UTF_8), new PrintStream(err, true, StandardCharsets.UTF_8));
    }

    private int rodar(String digitado, String... args) {
        return rodar(new StringReader(digitado), args);
    }

    private String saida() {
        return out.toString(StandardCharsets.UTF_8);
    }

    private String erro() {
        return err.toString(StandardCharsets.UTF_8);
    }

    @Test
    void interativoComOExemploDoEnunciado() {
        assertEquals(0, rodar("12\n30\n"));
        assertTrue(saida().startsWith("Digite o primeiro parâmetro"));
        assertTrue(saida().contains("Imprimindo o número 1" + System.lineSeparator()));
        assertTrue(saida().strip().endsWith("Imprimindo o número 18"));
    }

    @Test
    void parInvalidoPerguntaDeNovoEmVezDeEncerrar() {
        assertEquals(0, rodar("dez\n30\n12\n3\n5\n"));
        assertTrue(saida().contains("deve ser um número inteiro, mas foi \"dez\". Vamos de novo."));
        assertTrue(saida().contains("O segundo parâmetro deve ser maior que o primeiro. Vamos de novo."));
        assertEquals(2, saida().split("Imprimindo", -1).length - 1);
    }

    @Test
    void parametrosIguaisAvisamQueNaoHaContagem() {
        assertEquals(0, rodar("", "7", "7"));
        assertTrue(saida().contains("não há números para imprimir"));
    }

    @Test
    void entradaEncerradaDevolveCodigoUm() {
        assertEquals(1, rodar("12\n"));
        assertTrue(erro().contains("Contagem interrompida"));
    }

    @Test
    void modoPorArgumentos() {
        assertEquals(0, rodar("", "-2", "1"));
        assertEquals(3, saida().split("Imprimindo", -1).length - 1);
    }

    @Test
    void argumentosInvalidosDevolvemCodigoDois() {
        assertEquals(2, rodar("", "1"));
        assertTrue(erro().contains("Uso: Contador <primeiro> <segundo>"));
        assertEquals(2, rodar("", "30", "12"));
        assertTrue(erro().contains("O segundo parâmetro deve ser maior que o primeiro"));
        assertEquals(2, rodar("", "1", "x"));
        assertTrue(erro().contains("mas foi \"x\""));
    }

    @Test
    void falhaDeLeituraNaoEhEngolida() {
        Reader quebrado = new Reader() {
            @Override
            public int read(char[] cbuf, int off, int len) throws IOException {
                throw new IOException("terminal desconectado");
            }

            @Override
            public void close() {
            }
        };
        assertThrows(UncheckedIOException.class, () -> rodar(quebrado));
    }
}
