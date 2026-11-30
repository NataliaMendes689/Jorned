package br.com.dio.model;

import java.util.Collection;
import java.util.List;

import static br.com.dio.model.GameStatusEnum.COMPLETE;
import static br.com.dio.model.GameStatusEnum.INCOMPLETE;
import static br.com.dio.model.GameStatusEnum.NON_STARTED;

/** Tabuleiro 9x9 mutável; o status é derivado do estado das células. */
public class Board {

    private final List<List<Space>> spaces;

    public Board(List<List<Space>> spaces) {
        this.spaces = spaces;
    }

    public List<List<Space>> getSpaces() {
        return spaces;
    }

    public GameStatusEnum getStatus() {
        boolean nothingFilled = spaces.stream().flatMap(Collection::stream)
                .noneMatch(s -> !s.isFixed() && s.getCurrent() != null);
        if (nothingFilled) {
            return NON_STARTED;
        }
        boolean hasEmpty = spaces.stream().flatMap(Collection::stream)
                .anyMatch(s -> s.getCurrent() == null);
        return hasEmpty ? INCOMPLETE : COMPLETE;
    }

    public boolean hasErrors() {
        if (getStatus() == NON_STARTED) {
            return false;
        }
        return spaces.stream().flatMap(Collection::stream)
                .anyMatch(s -> s.getCurrent() != null && !s.getCurrent().equals(s.getExpected()));
    }

    public boolean changeValue(int col, int row, int value) {
        Space space = spaces.get(col).get(row);
        if (space.isFixed()) {
            return false;
        }
        space.setCurrent(value);
        return true;
    }

    public boolean clearValue(int col, int row) {
        Space space = spaces.get(col).get(row);
        if (space.isFixed()) {
            return false;
        }
        space.clearSpace();
        return true;
    }

    public void reset() {
        spaces.forEach(column -> column.forEach(Space::clearSpace));
    }

    public boolean gameIsFinished() {
        return !hasErrors() && getStatus() == COMPLETE;
    }
}
