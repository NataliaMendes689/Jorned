package br.com.dio.sudoku.solver;

import br.com.dio.sudoku.domain.Board;
import br.com.dio.sudoku.domain.Position;

import java.util.Optional;

/**
 * Resolvedor por backtracking com a heurística da célula mais restrita (menos candidatos).
 * Não altera o tabuleiro recebido; entradas com conflitos não têm solução.
 */
public final class Solver {

    /** Sugestão de jogada: valor correto para uma posição. */
    public record Hint(Position position, int value) {
    }

    private Solver() {
    }

    public static Optional<Board> solve(Board board) {
        if (board.hasConflicts()) {
            return Optional.empty();
        }
        return search(board);
    }

    /** Conta soluções até o limite informado, útil para verificar unicidade. */
    public static int countSolutions(Board board, int limit) {
        return board.hasConflicts() ? 0 : count(board, limit);
    }

    /** Sugere o valor da célula vazia mais restrita, segundo a solução do tabuleiro. */
    public static Optional<Hint> hint(Board board) {
        return solve(board).flatMap(solution -> {
            Position target = mostConstrained(board);
            return target == null ? Optional.empty()
                    : Optional.of(new Hint(target, solution.at(target).value()));
        });
    }

    private static Optional<Board> search(Board board) {
        Position target = mostConstrained(board);
        if (target == null) {
            return Optional.of(board);
        }
        for (int value : board.candidates(target)) {
            Optional<Board> result = search(board.place(target, value));
            if (result.isPresent()) {
                return result;
            }
        }
        return Optional.empty();
    }

    private static int count(Board board, int limit) {
        Position target = mostConstrained(board);
        if (target == null) {
            return 1;
        }
        int total = 0;
        for (int value : board.candidates(target)) {
            total += count(board.place(target, value), limit - total);
            if (total >= limit) {
                break;
            }
        }
        return total;
    }

    private static Position mostConstrained(Board board) {
        Position best = null;
        int bestSize = 10;
        for (int i = 0; i < Position.SIZE * Position.SIZE; i++) {
            Position p = Position.fromIndex(i);
            if (board.at(p).isEmpty()) {
                int size = board.candidates(p).size();
                if (size < bestSize) {
                    best = p;
                    bestSize = size;
                }
            }
        }
        return best;
    }
}
