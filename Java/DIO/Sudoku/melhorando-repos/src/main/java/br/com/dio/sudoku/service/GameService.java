package br.com.dio.sudoku.service;

import br.com.dio.sudoku.domain.Board;
import br.com.dio.sudoku.domain.Conflict;
import br.com.dio.sudoku.domain.GameStatus;
import br.com.dio.sudoku.domain.Position;
import br.com.dio.sudoku.domain.Puzzle;
import br.com.dio.sudoku.solver.Solver;

import java.util.List;
import java.util.Optional;

/**
 * Regras de uma partida, sem qualquer entrada/saída. Guarda apenas a referência para o
 * tabuleiro imutável atual; a interface de console consome estes métodos.
 */
public final class GameService {

    private final Puzzle puzzle;
    private Board current;

    public GameService(Puzzle puzzle) {
        this.puzzle = puzzle;
    }

    public boolean isStarted() {
        return current != null;
    }

    public void start() {
        if (current != null) {
            throw new IllegalStateException("O jogo já foi iniciado");
        }
        current = puzzle.start();
    }

    public void place(Position position, int value) {
        requireStarted();
        current = current.place(position, value);
    }

    public void remove(Position position) {
        requireStarted();
        current = current.remove(position);
    }

    public Board board() {
        requireStarted();
        return current;
    }

    public GameStatus status() {
        requireStarted();
        return current.status();
    }

    public List<Conflict> conflicts() {
        requireStarted();
        return current.conflicts();
    }

    public void reset() {
        requireStarted();
        current = current.cleared();
    }

    public Optional<Solver.Hint> hint() {
        requireStarted();
        return Solver.hint(current);
    }

    /** Conclui a partida apenas se o tabuleiro estiver completo e sem conflitos. */
    public boolean finish() {
        requireStarted();
        if (!current.isSolved()) {
            return false;
        }
        current = null;
        return true;
    }

    private void requireStarted() {
        if (current == null) {
            throw new IllegalStateException("O jogo ainda não foi iniciado");
        }
    }
}
