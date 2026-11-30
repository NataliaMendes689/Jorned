package br.com.dio.board.application;

import br.com.dio.board.MutableClock;
import br.com.dio.board.domain.Board;
import br.com.dio.board.domain.DomainException;
import br.com.dio.board.infrastructure.memory.InMemoryStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardServiceTest {

    private final MutableClock clock = new MutableClock(Instant.parse("2026-02-02T08:00:00Z"));
    private final InMemoryStore store = new InMemoryStore();
    private final BoardService boards = new BoardService(store, store);
    private final CardService cards = new CardService(store, store, store, store, store, clock);
    private final ReportService reports = new ReportService(store, store, clock);
    private Board board;

    @BeforeEach
    void setUp() {
        board = boards.create("Sprint", "A fazer", List.of("Fazendo"), "Feito", "Cancelado");
    }

    @Test
    void newCardStartsInInitialColumnUnblocked() {
        var card = cards.create(board.id(), "Configurar CI", "pipeline");
        assertEquals(board.initialColumn().id(), card.columnId());
        assertFalse(card.blocked());
        assertEquals(clock.instant(), card.createdAt());
    }

    @Test
    void fullFlowReachesFinalColumn() {
        var card = cards.create(board.id(), "Tarefa", "");
        cards.moveToNext(card.id());
        var done = cards.moveToNext(card.id());
        assertEquals("Feito", board.column(done.columnId()).name());
        assertThrows(DomainException.CardFinished.class, () -> cards.moveToNext(card.id()));
        assertThrows(DomainException.CardFinished.class, () -> cards.cancel(card.id()));
    }

    @Test
    void blockedCardStaysUntilUnblocked() {
        var card = cards.create(board.id(), "Tarefa", "");
        cards.block(card.id(), "Aguardando acesso");
        assertThrows(DomainException.CardBlocked.class, () -> cards.moveToNext(card.id()));
        var details = cards.details(card.id());
        assertTrue(details.card().blocked());
        assertEquals("Aguardando acesso", details.currentBlockReason());

        cards.unblock(card.id(), "Acesso liberado");
        var moved = cards.moveToNext(card.id());
        assertEquals("Fazendo", board.column(moved.columnId()).name());
        assertNull(cards.details(card.id()).currentBlockReason());
        assertEquals(1, cards.details(card.id()).blockCount());
    }

    @Test
    void cancelMovesToCancelColumnFromPending() {
        var card = cards.create(board.id(), "Tarefa", "");
        cards.moveToNext(card.id());
        assertEquals(board.cancelColumn().id(), cards.cancel(card.id()).columnId());
        assertThrows(DomainException.InvalidOperation.class, () -> cards.cancel(card.id()));
    }

    @Test
    void unblockWithoutReasonKeepsCardBlocked() {
        var card = cards.create(board.id(), "Tarefa", "");
        cards.block(card.id(), "Dependência externa");
        assertThrows(DomainException.InvalidCard.class, () -> cards.unblock(card.id(), " "));
        assertTrue(cards.details(card.id()).card().blocked());
    }

    @Test
    void unknownEntitiesRaiseNotFound() {
        assertThrows(DomainException.NotFound.class, () -> cards.create(999, "x", ""));
        assertThrows(DomainException.NotFound.class, () -> cards.moveToNext(999));
        assertThrows(DomainException.NotFound.class, () -> boards.delete(999));
    }

    @Test
    void deletingBoardRemovesItsCards() {
        var card = cards.create(board.id(), "Tarefa", "");
        boards.delete(board.id());
        assertThrows(DomainException.NotFound.class, () -> cards.details(card.id()));
        assertTrue(boards.list().isEmpty());
    }

    @Test
    void timeInColumnsUsesClock() {
        var card = cards.create(board.id(), "Tarefa", "");
        clock.advance(Duration.ofHours(2));
        cards.moveToNext(card.id());
        clock.advance(Duration.ofMinutes(30));

        var lines = reports.timeInColumns(board.id());
        assertEquals(2, lines.size());
        assertEquals("A fazer", lines.get(0).columnName());
        assertEquals(7200, lines.get(0).seconds());
        assertEquals("Fazendo", lines.get(1).columnName());
        assertEquals(1800, lines.get(1).seconds());
    }

    @Test
    void blockReportHasDurationsAndReasons() {
        var card = cards.create(board.id(), "Tarefa", "");
        cards.block(card.id(), "Esperando revisão");
        clock.advance(Duration.ofMinutes(45));
        cards.unblock(card.id(), "Revisado");
        cards.block(card.id(), "Ambiente fora");
        clock.advance(Duration.ofMinutes(10));

        var lines = reports.blocks(board.id());
        assertEquals(2, lines.size());
        assertEquals(2700, lines.get(0).seconds());
        assertEquals("Revisado", lines.get(0).unblockReason());
        assertEquals(600, lines.get(1).seconds());
        assertNull(lines.get(1).unblockedAt());
    }

    @Test
    void formatsDurations() {
        assertEquals("00h 00m 05s", ReportService.format(5));
        assertEquals("02h 03m 04s", ReportService.format(7384));
        assertEquals("1d 00h 00m 01s", ReportService.format(86_401));
    }
}
