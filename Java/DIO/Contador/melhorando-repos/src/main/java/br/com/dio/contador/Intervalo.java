package br.com.dio.contador;

import java.util.function.LongConsumer;

/**
 * Par de parâmetros já validado. A quantidade é calculada em {@code long},
 * então extremos como {@code Integer.MIN_VALUE} e {@code Integer.MAX_VALUE} não estouram.
 */
public record Intervalo(int primeiro, int segundo) {

    /** Teto de linhas impressas, para um erro de digitação não travar o terminal. */
    public static final long LIMITE = 100_000;

    public static Intervalo de(int primeiro, int segundo) throws ParametrosInvalidosException {
        if (primeiro > segundo) {
            throw new ParametrosInvalidosException("O segundo parâmetro deve ser maior que o primeiro");
        }
        long quantidade = (long) segundo - primeiro;
        if (quantidade > LIMITE) {
            throw new ParametrosInvalidosException(
                    "A contagem teria " + quantidade + " números; o limite é " + LIMITE);
        }
        return new Intervalo(primeiro, segundo);
    }

    public long quantidade() {
        return (long) segundo - primeiro;
    }

    public void contar(LongConsumer imprimir) {
        for (long i = 1; i <= quantidade(); i++) {
            imprimir.accept(i);
        }
    }
}
