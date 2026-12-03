package br.com.dio.contabanco;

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

    private int rodar(String digitado, String... args) {
        return Aplicacao.executar(args, new BufferedReader(new StringReader(digitado)),
                new PrintStream(out, true, StandardCharsets.UTF_8), new PrintStream(err, true, StandardCharsets.UTF_8));
    }

    private String saida() {
        return out.toString(StandardCharsets.UTF_8);
    }

    private String erro() {
        return err.toString(StandardCharsets.UTF_8);
    }

    @Test
    void cadastroInterativoComOExemploDoEnunciado() {
        assertEquals(0, rodar("1021\n067-8\nMARIO ANDRADE\n237.48\n"));
        assertTrue(saida().startsWith("Por favor, digite o número da Conta !"));
        assertTrue(saida().contains("Olá MARIO ANDRADE, obrigado por criar uma conta em nosso banco, "
                + "sua agência é 067-8, conta 1021 e seu saldo R$ 237,48 já está disponível para saque."));
    }

    @Test
    void entradaInvalidaPerguntaDeNovoEmVezDeQuebrar() {
        assertEquals(0, rodar("mil\n1021\n0678\n067-8\n\nMARIO\n1.234,56\n1234,56\n"));
        assertEquals(4, saida().split("Entrada inválida", -1).length - 1);
        assertTrue(saida().contains("conta 1021 e seu saldo R$ 1.234,56"));
    }

    @Test
    void entradaEncerradaNoMeioDevolveCodigoUm() {
        assertEquals(1, rodar("1021\n067-8\n"));
        assertTrue(erro().contains("Cadastro interrompido"));
    }

    @Test
    void modoPorArgumentos() {
        assertEquals(0, rodar("", "--nome", "MARIO ANDRADE", "--numero", "1021", "--agencia", "067-8", "--saldo", "237,48"));
        assertTrue(saida().contains("conta 1021 e seu saldo R$ 237,48"));
    }

    @Test
    void argumentosInvalidosDevolvemCodigoDois() {
        assertEquals(2, rodar("", "--numero"));
        assertTrue(erro().contains("Falta o valor de --numero"));
        assertEquals(2, rodar("", "--cpf", "1"));
        assertTrue(erro().contains("Argumento desconhecido: --cpf"));
        assertEquals(2, rodar("", "--numero", "1", "--numero", "2"));
        assertTrue(erro().contains("Argumento repetido: --numero"));
        assertEquals(2, rodar("", "--numero", "1021"));
        assertTrue(erro().contains("Falta o argumento --agencia"));
        assertEquals(2, rodar("", "--numero", "1021", "--agencia", "067-8", "--nome", "A", "--saldo", "-3"));
        assertTrue(erro().contains("saldo"));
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
        var cadastro = new Cadastro(new BufferedReader(quebrado), new PrintStream(out, true, StandardCharsets.UTF_8));
        assertThrows(UncheckedIOException.class, cadastro::executar);
    }
}
