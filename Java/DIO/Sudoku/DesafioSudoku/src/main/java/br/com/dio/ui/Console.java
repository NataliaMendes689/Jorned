package br.com.dio.ui;

import br.com.dio.model.Board;
import br.com.dio.model.Space;
import br.com.dio.util.NumberText;

import java.util.ArrayList;
import java.util.List;

import static br.com.dio.util.BoardTemplate.BOARD_TEMPLATE;

/** Renderização do tabuleiro no terminal. */
public final class Console {

    private Console() {
    }

    public static String render(Board board) {
        List<Object> cells = new ArrayList<>();
        for (int row = 0; row < 9; row++) {
            for (int col = 0; col < 9; col++) {
                Space space = board.getSpaces().get(col).get(row);
                cells.add(NumberText.format(space.getCurrent(), space.isFixed()));
            }
        }
        return String.format(BOARD_TEMPLATE, cells.toArray());
    }
}
