package br.com.dio.sudoku.domain;

/** Coordenada de uma célula; ambos os eixos variam de 0 a 8. */
public record Position(int col, int row) {

    public static final int SIZE = 9;

    public Position {
        if (col < 0 || col >= SIZE || row < 0 || row >= SIZE) {
            throw new IllegalArgumentException("Posição fora do tabuleiro: " + col + "," + row);
        }
    }

    public int index() {
        return row * SIZE + col;
    }

    public static Position fromIndex(int index) {
        return new Position(index % SIZE, index / SIZE);
    }

    public int box() {
        return (row / 3) * 3 + col / 3;
    }
}
