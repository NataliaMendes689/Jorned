package br.com.dio.sudoku;

import br.com.dio.sudoku.domain.Board;
import br.com.dio.sudoku.domain.Position;
import br.com.dio.sudoku.domain.Puzzle;
import br.com.dio.sudoku.solver.Solver;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SolverTest {

    @Test
    void solvesSamplePuzzleToItsReference() {
        Puzzle puzzle = TestData.samplePuzzle();
        Optional<Board> solution = Solver.solve(puzzle.start());
        assertTrue(solution.isPresent());
        assertTrue(solution.get().isSolved());
        for (int i = 0; i < 81; i++) {
            Position p = Position.fromIndex(i);
            assertEquals(puzzle.reference().at(p).value(), solution.get().at(p).value());
        }
    }

    @Test
    void samplePuzzleHasUniqueSolution() {
        assertEquals(1, Solver.countSolutions(TestData.samplePuzzle().start(), 2));
    }

    @Test
    void emptyBoardIsSolvable() {
        assertTrue(Solver.solve(Board.empty()).orElseThrow().isSolved());
    }

    @Test
    void conflictingBoardHasNoSolution() {
        Board board = Board.empty().withGiven(new Position(0, 0), 5).withGiven(new Position(1, 0), 5);
        assertTrue(Solver.solve(board).isEmpty());
        assertEquals(0, Solver.countSolutions(board, 2));
    }

    @Test
    void hintMatchesTheSolution() {
        Puzzle puzzle = TestData.samplePuzzle();
        Solver.Hint hint = Solver.hint(puzzle.start()).orElseThrow();
        assertTrue(puzzle.start().at(hint.position()).isEmpty());
        assertEquals(puzzle.reference().at(hint.position()).value(), hint.value());
    }

    @Test
    void solverDoesNotMutateInput() {
        Board start = TestData.samplePuzzle().start();
        int before = start.emptyCount();
        Solver.solve(start);
        assertEquals(before, start.emptyCount());
    }
}
