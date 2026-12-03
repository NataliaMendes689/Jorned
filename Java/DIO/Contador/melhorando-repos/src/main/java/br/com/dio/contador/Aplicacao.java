package br.com.dio.contador;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;

/**
 * Fluxo completo sem depender de {@code System}: com dois argumentos roda direto,
 * sem argumentos pergunta pelo terminal e repete a pergunta enquanto o par for inválido.
 * Devolve o código de saída: 0 sucesso, 1 entrada encerrada, 2 argumentos inválidos.
 */
public final class Aplicacao {

    private Aplicacao() {
    }

    public static int executar(String[] args, BufferedReader leitor, PrintStream out, PrintStream err) {
        if (args.length > 0) {
            return porArgumentos(args, out, err);
        }
        try {
            imprimir(perguntar(leitor, out), out);
            return 0;
        } catch (EntradaEncerrada e) {
            err.println("Contagem interrompida: a entrada terminou antes dos dois parâmetros.");
            return 1;
        }
    }

    private static int porArgumentos(String[] args, PrintStream out, PrintStream err) {
        try {
            if (args.length != 2) {
                throw new ParametrosInvalidosException("Uso: Contador <primeiro> <segundo>");
            }
            imprimir(Intervalo.de(Parametros.inteiro("primeiro", args[0]),
                    Parametros.inteiro("segundo", args[1])), out);
            return 0;
        } catch (ParametrosInvalidosException e) {
            err.println(e.getMessage());
            return 2;
        }
    }

    private static Intervalo perguntar(BufferedReader leitor, PrintStream out) {
        while (true) {
            try {
                int primeiro = Parametros.inteiro("primeiro", ler(leitor, out, "Digite o primeiro parâmetro"));
                int segundo = Parametros.inteiro("segundo", ler(leitor, out, "Digite o segundo parâmetro"));
                return Intervalo.de(primeiro, segundo);
            } catch (ParametrosInvalidosException e) {
                out.println(e.getMessage() + ". Vamos de novo.");
            }
        }
    }

    private static String ler(BufferedReader leitor, PrintStream out, String pergunta) {
        out.println(pergunta);
        try {
            String linha = leitor.readLine();
            if (linha == null) {
                throw new EntradaEncerrada();
            }
            return linha;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void imprimir(Intervalo intervalo, PrintStream out) {
        if (intervalo.quantidade() == 0) {
            out.println("Os parâmetros são iguais: não há números para imprimir.");
        }
        intervalo.contar(i -> out.println("Imprimindo o número " + i));
    }

    private static final class EntradaEncerrada extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }
}
