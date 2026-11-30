package br.com.dio.sudoku.domain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Tabuleiro 9x9 imutável. Toda jogada devolve um novo tabuleiro (copy-on-write);
 * o invariante é que pistas fixas nunca são alteradas.
 */
public final class Board {

    private static final int CELLS = Position.SIZE * Position.SIZE;
    private static final Cell EMPTY = new Cell.Empty();

    private final Cell[] cells;

    private Board(Cell[] cells) {
        this.cells = cells;
    }

    public static Board empty() {
        Cell[] cells = new Cell[CELLS];
        Arrays.fill(cells, EMPTY);
        return new Board(cells);
    }

    public Cell at(Position position) {
        return cells[position.index()];
    }

    public Board withGiven(Position position, int value) {
        return replace(position, new Cell.Given(value));
    }

    public Board place(Position position, int value) {
        requireNotGiven(position);
        return replace(position, new Cell.Filled(value));
    }

    public Board remove(Position position) {
        requireNotGiven(position);
        return replace(position, EMPTY);
    }

    /** Remove todos os números digitados, preservando as pistas fixas. */
    public Board cleared() {
        Cell[] copy = cells.clone();
        for (int i = 0; i < CELLS; i++) {
            if (copy[i] instanceof Cell.Filled) {
                copy[i] = EMPTY;
            }
        }
        return new Board(copy);
    }

    public boolean hasPlayerMoves() {
        return Arrays.stream(cells).anyMatch(c -> c instanceof Cell.Filled);
    }

    public int emptyCount() {
        return (int) Arrays.stream(cells).filter(Cell::isEmpty).count();
    }

    public boolean isFull() {
        return emptyCount() == 0;
    }

    /** Valores que ainda podem ser colocados na posição sem repetir linha, coluna ou bloco. */
    public List<Integer> candidates(Position position) {
        boolean[] used = new boolean[10];
        for (int i = 0; i < CELLS; i++) {
            Position other = Position.fromIndex(i);
            if (!other.equals(position) && sharesUnit(position, other)) {
                used[cells[i].value()] = true;
            }
        }
        List<Integer> result = new ArrayList<>();
        for (int v = 1; v <= 9; v++) {
            if (!used[v]) {
                result.add(v);
            }
        }
        return result;
    }

    /** Todas as repetições existentes; vazio significa que nenhuma regra é violada. */
    public List<Conflict> conflicts() {
        List<Conflict> found = new ArrayList<>();
        for (int unit = 0; unit < Position.SIZE; unit++) {
            collect(found, Conflict.Unit.ROW, unit);
            collect(found, Conflict.Unit.COLUMN, unit);
            collect(found, Conflict.Unit.BOX, unit);
        }
        return found;
    }

    public boolean hasConflicts() {
        return !conflicts().isEmpty();
    }

    public GameStatus status() {
        if (!hasPlayerMoves()) {
            return GameStatus.NOT_STARTED;
        }
        return isFull() ? GameStatus.COMPLETE : GameStatus.IN_PROGRESS;
    }

    public boolean isSolved() {
        return isFull() && !hasConflicts();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Board board && Arrays.equals(cells, board.cells);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(cells);
    }

    private void requireNotGiven(Position position) {
        if (at(position) instanceof Cell.Given) {
            throw new IllegalStateException("A posição " + position.col() + "," + position.row() + " tem um valor fixo");
        }
    }

    private Board replace(Position position, Cell cell) {
        Cell[] copy = cells.clone();
        copy[position.index()] = cell;
        return new Board(copy);
    }

    private static boolean sharesUnit(Position a, Position b) {
        return a.col() == b.col() || a.row() == b.row() || a.box() == b.box();
    }

    private void collect(List<Conflict> found, Conflict.Unit unit, int index) {
        List<List<Position>> byValue = new ArrayList<>();
        for (int v = 0; v <= 9; v++) {
            byValue.add(new ArrayList<>());
        }
        for (int i = 0; i < CELLS; i++) {
            Position p = Position.fromIndex(i);
            int owner = switch (unit) {
                case ROW -> p.row();
                case COLUMN -> p.col();
                case BOX -> p.box();
            };
            if (owner == index && !cells[i].isEmpty()) {
                byValue.get(cells[i].value()).add(p);
            }
        }
        for (int v = 1; v <= 9; v++) {
            if (byValue.get(v).size() > 1) {
                found.add(new Conflict(unit, index, v, byValue.get(v)));
            }
        }
    }
}
