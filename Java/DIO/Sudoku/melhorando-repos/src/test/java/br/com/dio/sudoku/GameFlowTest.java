package br.com.dio.sudoku;

import br.com.dio.sudoku.domain.Board;
import br.com.dio.sudoku.domain.GameStatus;
import br.com.dio.sudoku.domain.Position;
import br.com.dio.sudoku.domain.Puzzle;
import br.com.dio.sudoku.service.GameService;
import br.com.dio.sudoku.ui.ConsoleUi;
import br.com.dio.sudoku.ui.GameInput;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameFlowTest {

    /** Console falso: entrada roteirizada e saída capturada. */
    private static final class FakeConsole implements GameInput {
        private final Deque<String> script;
        final List<String> output = new ArrayList<>();

        FakeConsole(String... lines) {
            script = new ArrayDeque<>(Arrays.asList(lines));
        }

        @Override
        public Optional<String> nextLine() {
            return Optional.ofNullable(script.pollFirst());
        }

        String transcript() {
            return String.join("\n", output);
        }
    }

    private static String play(GameService game, String... lines) {
        FakeConsole console = new FakeConsole(lines);
        new ConsoleUi(game, console, console.output::add).run();
        return console.transcript();
    }

    private static GameService newGame() {
        return new GameService(TestData.samplePuzzle());
    }

    @Test
    void actionsBeforeStartAreRefused() {
        String out = play(newGame(), "4", "8");
        assertTrue(out.contains("O jogo ainda não foi iniciado"));
    }

    @Test
    void startingTwiceIsRefused() {
        String out = play(newGame(), "1", "1", "8");
        assertTrue(out.contains("O jogo já foi iniciado"));
    }

    @Test
    void statusIsNotStartedWithoutMovesAndIncompleteAfterOne() {
        GameService game = newGame();
        String out = play(game, "1", "5", "2", "0", "0", "4", "5", "8");
        assertTrue(out.contains("status não iniciado"));
        assertTrue(out.contains("status incompleto"));
        assertEquals(GameStatus.IN_PROGRESS, game.status());
    }

    @Test
    void placingOnGivenCellShowsFixedMessage() {
        String out = play(newGame(), "1", "2", "2", "0", "9", "8");
        assertTrue(out.contains("tem um valor fixo"));
    }

    @Test
    void invalidNumbersAreAskedAgain() {
        String out = play(newGame(), "1", "2", "x", "10", "0", "0", "4", "8");
        assertTrue(out.contains("Informe um número entre 0 e 8"));
    }

    @Test
    void duplicateValueIsReportedAsError() {
        String out = play(newGame(), "1", "2", "0", "0", "9", "5", "8");
        assertTrue(out.contains("O jogo contém erros"));
        assertTrue(out.contains("Valor 9 repetido"));
    }

    @Test
    void clearGameRequiresConfirmation() {
        GameService game = newGame();
        play(game, "1", "2", "0", "0", "4", "6", "talvez", "nao", "8");
        assertTrue(game.board().hasPlayerMoves());
        play(game, "6", "sim", "8");
        assertFalse(game.board().hasPlayerMoves());
    }

    @Test
    void hintIsPrintedAndPlayingAllHintsFinishesTheGame() {
        GameService game = newGame();
        game.start();
        while (!game.board().isFull()) {
            var hint = game.hint().orElseThrow();
            game.place(hint.position(), hint.value());
        }
        String out = play(game, "7", "8");
        assertTrue(out.contains("Parabéns"));
        assertFalse(game.isStarted());
    }

    @Test
    void finishWithEmptySpacesIsRefused() {
        String out = play(newGame(), "1", "7", "8");
        assertTrue(out.contains("ainda precisa preencher"));
    }

    @Test
    void finishWithErrorsIsRefused() {
        GameService game = newGame();
        game.start();
        Board reference = TestData.samplePuzzle().reference();
        for (int i = 0; i < 81; i++) {
            Position p = Position.fromIndex(i);
            if (game.board().at(p).isEmpty()) {
                int v = reference.at(p).value();
                game.place(p, v == 1 ? 2 : 1);
            }
        }
        assertTrue(play(game, "7", "8").contains("contém erros"));
    }

    @Test
    void hintOptionPrintsSuggestion() {
        String out = play(newGame(), "1", "9", "8");
        assertTrue(out.contains("Dica: coloque"));
    }

    @Test
    void unknownOptionAndEndOfInputAreHandled() {
        String out = play(newGame(), "42");
        assertTrue(out.contains("Opção inválida"));
        assertThrows(IllegalStateException.class, () -> newGame().board());
    }
}
