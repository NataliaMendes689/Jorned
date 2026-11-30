package br.com.dio.sudoku;

import br.com.dio.sudoku.domain.Board;
import br.com.dio.sudoku.domain.Cell;
import br.com.dio.sudoku.domain.Conflict;
import br.com.dio.sudoku.domain.GameStatus;
import br.com.dio.sudoku.domain.Position;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoardTest {

    @Test
    void placeReturnsNewBoardAndKeepsOriginal() {
        Board original = Board.empty();
        Board moved = original.place(new Position(1, 1), 5);
        assertTrue(original.at(new Position(1, 1)).isEmpty());
        assertEquals(new Cell.Filled(5), moved.at(new Position(1, 1)));
    }

    @Test
    void givenCellsCannotBeChanged() {
        Board board = Board.empty().withGiven(new Position(0, 0), 3);
        assertThrows(IllegalStateException.class, () -> board.place(new Position(0, 0), 4));
        assertThrows(IllegalStateException.class, () -> board.remove(new Position(0, 0)));
    }

    @Test
    void detectsRowConflict() {
        Board board = Board.empty().place(new Position(0, 0), 5).place(new Position(8, 0), 5);
        List<Conflict> conflicts = board.conflicts();
        assertTrue(conflicts.stream().anyMatch(c -> c.unit() == Conflict.Unit.ROW && c.index() == 0 && c.value() == 5));
    }

    @Test
    void detectsColumnConflict() {
        Board board = Board.empty().place(new Position(4, 0), 7).place(new Position(4, 8), 7);
        assertTrue(board.conflicts().stream().anyMatch(c -> c.unit() == Conflict.Unit.COLUMN && c.index() == 4));
    }

    @Test
    void detectsBoxConflict() {
        Board board = Board.empty().place(new Position(0, 0), 2).place(new Position(2, 2), 2);
        assertTrue(board.conflicts().stream().anyMatch(c -> c.unit() == Conflict.Unit.BOX && c.index() == 0));
    }

    @Test
    void candidatesExcludeUsedValuesInRowColumnAndBox() {
        Board board = Board.empty()
                .place(new Position(1, 0), 1)
                .place(new Position(0, 1), 2)
                .place(new Position(2, 2), 3);
        assertEquals(List.of(4, 5, 6, 7, 8, 9), board.candidates(new Position(0, 0)));
    }

    @Test
    void statusFollowsPlayerProgress() {
        Board given = Board.empty().withGiven(new Position(0, 0), 1);
        assertEquals(GameStatus.NOT_STARTED, given.status());
        assertEquals(GameStatus.IN_PROGRESS, given.place(new Position(1, 0), 2).status());
    }

    @Test
    void clearedKeepsGivensAndDropsMoves() {
        Board board = Board.empty().withGiven(new Position(0, 0), 1).place(new Position(1, 0), 2).cleared();
        assertEquals(new Cell.Given(1), board.at(new Position(0, 0)));
        assertFalse(board.hasPlayerMoves());
    }

    @Test
    void officialSampleReferenceIsAValidSolvedGrid() {
        Board reference = TestData.samplePuzzle().reference();
        assertTrue(reference.isSolved());
        assertTrue(reference.conflicts().isEmpty());
    }

    @Test
    void positionRejectsOutOfBoardCoordinates() {
        assertThrows(IllegalArgumentException.class, () -> new Position(9, 0));
        assertThrows(IllegalArgumentException.class, () -> new Position(0, -1));
    }
}
