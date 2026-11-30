package br.com.dio.sudoku.ui;

import br.com.dio.sudoku.domain.Board;
import br.com.dio.sudoku.domain.Cell;
import br.com.dio.sudoku.domain.Position;

/** Desenha o tabuleiro em texto: pistas entre colchetes, números do jogador com espaço. */
public final class BoardRenderer {

    private static final String SEPARATOR = "+---------+---------+---------+";

    private BoardRenderer() {
    }

    public static String render(Board board) {
        StringBuilder out = new StringBuilder(SEPARATOR).append('\n');
        for (int row = 0; row < 9; row++) {
            out.append('|');
            for (int col = 0; col < 9; col++) {
                out.append(symbol(board.at(new Position(col, row))));
                if (col % 3 == 2) {
                    out.append('|');
                }
            }
            out.append('\n');
            if (row % 3 == 2) {
                out.append(SEPARATOR).append('\n');
            }
        }
        return out.toString().stripTrailing();
    }

    private static String symbol(Cell cell) {
        return switch (cell) {
            case Cell.Empty e -> " . ";
            case Cell.Given g -> "[" + g.value() + "]";
            case Cell.Filled f -> " " + f.value() + " ";
        };
    }
}
