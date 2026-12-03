package br.com.dio.contabanco;

import java.io.BufferedReader;
import java.io.PrintStream;

/**
 * Orquestra uma execução e devolve o código de saída, sem tocar em
 * {@code System.in/out/exit}. Sem argumentos, abre o cadastro interativo; com
 * argumentos, usa o modo não interativo. Códigos: 0 sucesso, 1 entrada
 * encerrada antes do fim, 2 argumentos inválidos.
 */
public final class Aplicacao {

    private Aplicacao() {
    }

    public static int executar(String[] args, BufferedReader entrada, PrintStream saida, PrintStream erro) {
        if (args.length > 0) {
            try {
                saida.println(Mensagem.boasVindas(Argumentos.ler(args)));
                return 0;
            } catch (EntradaInvalidaException e) {
                erro.println(e.getMessage());
                return 2;
            }
        }
        return new Cadastro(entrada, saida).executar()
                .map(conta -> {
                    saida.println(Mensagem.boasVindas(conta));
                    return 0;
                })
                .orElseGet(() -> {
                    erro.println("Cadastro interrompido antes de todos os campos serem preenchidos.");
                    return 1;
                });
    }
}
