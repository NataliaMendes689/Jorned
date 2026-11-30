package br.com.dio.board.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static br.com.dio.board.domain.ColumnKind.CANCEL;
import static br.com.dio.board.domain.ColumnKind.FINAL;
import static br.com.dio.board.domain.ColumnKind.INITIAL;
import static br.com.dio.board.domain.ColumnKind.PENDING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BoardTest {

    private static BoardColumn col(long id, int order, ColumnKind kind) {
        return new BoardColumn(id, "c" + id, order, kind);
    }

    @Test
    void createBuildsOfficialOrder() {
        var board = Board.create("Sprint", "A fazer", List.of("Fazendo", "Revisão"), "Feito", "Cancelado");
        assertEquals(List.of(INITIAL, PENDING, PENDING, FINAL, CANCEL),
                board.columns().stream().map(BoardColumn::kind).toList());
        assertEquals(List.of(0, 1, 2, 3, 4), board.columns().stream().map(BoardColumn::order).toList());
    }

    @Test
    void minimalBoardHasThreeColumns() {
        var board = Board.create("Mínimo", "Início", List.of(), "Fim", "Cancelado");
        assertEquals(3, board.columns().size());
    }

    @Test
    void rejectsFewerThanThreeColumns() {
        assertThrows(DomainException.InvalidBoard.class,
                () -> new Board(1, "x", List.of(col(1, 0, INITIAL), col(2, 1, CANCEL))));
    }

    @Test
    void rejectsInitialNotFirst() {
        assertThrows(DomainException.InvalidBoard.class, () -> new Board(1, "x",
                List.of(col(1, 0, PENDING), col(2, 1, INITIAL), col(3, 2, FINAL), col(4, 3, CANCEL))));
    }

    @Test
    void rejectsCancelBeforeFinal() {
        assertThrows(DomainException.InvalidBoard.class, () -> new Board(1, "x",
                List.of(col(1, 0, INITIAL), col(2, 1, CANCEL), col(3, 2, FINAL))));
    }

    @Test
    void rejectsDuplicatedFinal() {
        assertThrows(DomainException.InvalidBoard.class, () -> new Board(1, "x",
                List.of(col(1, 0, INITIAL), col(2, 1, FINAL), col(3, 2, FINAL), col(4, 3, CANCEL))));
    }

    @Test
    void rejectsGapInOrder() {
        assertThrows(DomainException.InvalidBoard.class, () -> new Board(1, "x",
                List.of(col(1, 0, INITIAL), col(2, 2, FINAL), col(3, 3, CANCEL))));
    }

    @Test
    void sortsColumnsByOrderBeforeValidating() {
        var board = new Board(1, "x", List.of(col(3, 2, CANCEL), col(1, 0, INITIAL), col(2, 1, FINAL)));
        assertEquals(1, board.initialColumn().id());
        assertEquals(3, board.cancelColumn().id());
    }

    @Test
    void rejectsBlankNames() {
        assertThrows(DomainException.InvalidBoard.class, () -> Board.create(" ", "a", List.of(), "b", "c"));
        assertThrows(DomainException.InvalidBoard.class, () -> Board.create("x", "", List.of(), "b", "c"));
    }
}
