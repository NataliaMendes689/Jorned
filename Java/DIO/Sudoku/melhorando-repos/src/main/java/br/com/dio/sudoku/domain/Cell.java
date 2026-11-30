package br.com.dio.sudoku.domain;

/** Estado de uma célula: vazia, pista fixa do desafio ou número digitado pelo jogador. */
public sealed interface Cell {

    /** Valor da célula ou 0 quando vazia. */
    int value();

    default boolean isEmpty() {
        return value() == 0;
    }

    record Empty() implements Cell {
        @Override
        public int value() {
            return 0;
        }
    }

    record Given(int value) implements Cell {
        public Given {
            requireDigit(value);
        }
    }

    record Filled(int value) implements Cell {
        public Filled {
            requireDigit(value);
        }
    }

    private static void requireDigit(int value) {
        if (value < 1 || value > 9) {
            throw new IllegalArgumentException("Valor deve estar entre 1 e 9: " + value);
        }
    }
}
