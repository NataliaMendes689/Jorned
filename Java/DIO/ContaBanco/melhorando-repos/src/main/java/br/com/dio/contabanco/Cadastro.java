package br.com.dio.contabanco;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.util.Optional;
import java.util.function.Function;

/**
 * Cadastro interativo: pergunta cada campo e, se o valor for inválido, mostra o
 * motivo e pergunta de novo, em vez de derrubar o programa com uma
 * {@code InputMismatchException} como o {@code Scanner} da primeira entrega.
 * Recebe leitor e saída por parâmetro para ser testado sem terminal.
 */
public final class Cadastro {

    private final BufferedReader entrada;
    private final PrintStream saida;

    public Cadastro(BufferedReader entrada, PrintStream saida) {
        this.entrada = entrada;
        this.saida = saida;
    }

    /** Devolve a conta preenchida, ou vazio se a entrada terminar (Ctrl+D / Ctrl+Z) antes do fim. */
    public Optional<Conta> executar() {
        try {
            var numero = perguntar("Por favor, digite o número da Conta !", Campos::numero);
            var agencia = perguntar("Por favor, digite o número da Agência !", Campos::agencia);
            var nome = perguntar("Por favor, digite o seu Nome !", Campos::nome);
            var saldo = perguntar("Por favor, digite o seu Saldo !", Campos::saldo);
            return Optional.of(new Conta(numero, agencia, nome, saldo));
        } catch (EntradaEncerrada e) {
            return Optional.empty();
        }
    }

    private <T> T perguntar(String pergunta, Function<String, T> conversor) {
        while (true) {
            saida.println(pergunta);
            String linha = lerLinha();
            try {
                return conversor.apply(linha);
            } catch (EntradaInvalidaException e) {
                saida.println("Entrada inválida: " + e.getMessage());
            }
        }
    }

    private String lerLinha() {
        try {
            String linha = entrada.readLine();
            if (linha == null) {
                throw new EntradaEncerrada();
            }
            return linha;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static final class EntradaEncerrada extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }
}
