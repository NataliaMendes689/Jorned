package br.com.dio.contabanco;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/** Casca do {@code main}: liga o terminal real à {@link Aplicacao} e repassa o código de saída. */
public final class ContaTerminal {

    private ContaTerminal() {
    }

    public static void main(String[] args) {
        var entrada = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        var saida = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        var erro = new PrintStream(System.err, true, StandardCharsets.UTF_8);
        System.exit(Aplicacao.executar(args, entrada, saida, erro));
    }
}
