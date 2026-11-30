package br.com.dio.board.ui;

import br.com.dio.board.MutableClock;
import br.com.dio.board.application.BoardService;
import br.com.dio.board.application.CardService;
import br.com.dio.board.application.ReportService;
import br.com.dio.board.infrastructure.memory.InMemoryStore;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;

class BoardConsoleTest {

    private final MutableClock clock = new MutableClock(Instant.parse("2026-04-01T10:00:00Z"));
    private final List<String> output = new ArrayList<>();

    private String run(String... lines) {
        var store = new InMemoryStore();
        var script = new ArrayDeque<>(List.of(lines));
        Console.Input in = () -> {
            clock.advance(Duration.ofMinutes(1));
            return Optional.ofNullable(script.poll());
        };
        new BoardConsole(new BoardService(store, store), new CardService(store, store, store, store, store, clock),
                new ReportService(store, store, clock), in, output::add).run();
        return String.join("\n", output);
    }

    private static String[] createBoard() {
        return new String[]{"1", "Sprint", "A fazer", "1", "Fazendo", "Feito", "Cancelado"};
    }

    private static String[] concat(String[] a, String... b) {
        var all = new ArrayList<>(List.of(a));
        all.addAll(List.of(b));
        return all.toArray(String[]::new);
    }

    @Test
    void scriptedSessionCoversChallengeMenu() {
        var text = run(concat(createBoard(), "2", "1",
                "1", "Escrever testes", "JUnit 5",
                "2", "6",
                "3", "6", "Aguardando revisão",
                "2", "6",
                "4", "6", "Revisado",
                "5", "6",
                "6", "8", "6", "9", "10", "11", "0"));
        assertTrue(text.contains("Board criado com id 1"));
        assertTrue(text.contains("Card criado com id 6"));
        assertTrue(text.contains("Card 6 movido para Fazendo"));
        assertTrue(text.contains("Erro: O card 6 está bloqueado"));
        assertTrue(text.contains("Card 6 cancelado"));
        assertTrue(text.contains("Coluna 5 [Cancelado] CANCEL: 1 card(s)"));
        assertTrue(text.contains("Bloqueios registrados: 1"));
        assertTrue(text.contains("motivo: Aguardando revisão | desbloqueio: Revisado"));
        assertTrue(text.endsWith("Até logo!"));
    }

    @Test
    void invalidInputShowsErrorAndContinues() {
        var text = run("9", "2", "abc", "2", "42", "0");
        assertTrue(text.contains("Opção inválida"));
        assertTrue(text.contains("Erro: Número inválido: abc"));
        assertTrue(text.contains("Erro: Board 42 não encontrado"));
    }

    @Test
    void endOfInputExitsGracefully() {
        var text = run(createBoard()[0], "Sprint");
        assertTrue(text.endsWith("Até logo!"));
    }

    @Test
    void listAndDeleteBoards() {
        var text = run(concat(createBoard(), "4", "3", "1", "4", "0"));
        assertTrue(text.contains("1 - Sprint"));
        assertTrue(text.contains("Board 1 excluído"));
    }
}
