package br.com.dio.board.ui;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/** Portas de entrada e saída do console, com a implementação padrão sobre System.in/out. */
public final class Console {

    private Console() {
    }

    /** Lê uma linha; vazio significa fim da entrada. */
    @FunctionalInterface
    public interface Input {
        Optional<String> readLine();
    }

    @FunctionalInterface
    public interface Output {
        void println(String line);
    }

    public static Input stdin() {
        var reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        return () -> {
            try {
                return Optional.ofNullable(reader.readLine());
            } catch (IOException ex) {
                throw new UncheckedIOException(ex);
            }
        };
    }

    public static Output stdout() {
        var out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        return out::println;
    }
}
