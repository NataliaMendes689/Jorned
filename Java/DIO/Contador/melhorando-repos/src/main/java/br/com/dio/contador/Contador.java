package br.com.dio.contador;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Casca do {@code main}: liga o terminal à {@link Aplicacao} e repassa o código de saída. */
public final class Contador {

    private Contador() {
    }

    public static void main(String[] args) {
        var leitor = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        System.exit(Aplicacao.executar(args, leitor, System.out, System.err));
    }
}
