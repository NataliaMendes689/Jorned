package br.com.dio.sudoku.domain;

import java.util.List;

/** Repetição de um valor dentro de uma linha, coluna ou bloco 3x3. */
public record Conflict(Unit unit, int index, int value, List<Position> positions) {

    public enum Unit { ROW, COLUMN, BOX }

    public Conflict {
        positions = List.copyOf(positions);
    }
}
