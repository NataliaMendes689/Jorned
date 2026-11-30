package br.com.dio.board.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardWorkflowTest {

    private static final Instant T0 = Instant.parse("2026-01-05T09:00:00Z");

    /** Colunas com ids 10 (inicial), 11 e 12 (pendentes), 13 (final), 14 (cancelamento). */
    private final Board board = new Board(1, "Sprint", List.of(
            new BoardColumn(10, "A fazer", 0, ColumnKind.INITIAL),
            new BoardColumn(11, "Fazendo", 1, ColumnKind.PENDING),
            new BoardColumn(12, "Revisão", 2, ColumnKind.PENDING),
            new BoardColumn(13, "Feito", 3, ColumnKind.FINAL),
            new BoardColumn(14, "Cancelado", 4, ColumnKind.CANCEL)));

    private static Card cardIn(long columnId) {
        return new Card(7, 1, columnId, "Tarefa", "desc", T0, false);
    }

    @Test
    void movesOnlyToImmediateNextColumn() {
        assertEquals(11, CardWorkflow.nextColumn(board, cardIn(10)).id());
        assertEquals(12, CardWorkflow.nextColumn(board, cardIn(11)).id());
        assertEquals(13, CardWorkflow.nextColumn(board, cardIn(12)).id());
    }

    @Test
    void finalColumnCannotMoveForward() {
        assertThrows(DomainException.CardFinished.class, () -> CardWorkflow.nextColumn(board, cardIn(13)));
    }

    @Test
    void cancelledCardCannotMove() {
        assertThrows(DomainException.InvalidOperation.class, () -> CardWorkflow.nextColumn(board, cardIn(14)));
    }

    @Test
    void cancelAllowedFromInitialAndPendings() {
        for (long column : new long[]{10, 11, 12}) {
            assertEquals(14, CardWorkflow.cancelColumn(board, cardIn(column)).id());
        }
    }

    @Test
    void finalCardCannotBeCancelled() {
        assertThrows(DomainException.CardFinished.class, () -> CardWorkflow.cancelColumn(board, cardIn(13)));
    }

    @Test
    void blockedCardCannotMoveOrCancel() {
        var blocked = cardIn(11).withBlocked(true);
        assertThrows(DomainException.CardBlocked.class, () -> CardWorkflow.nextColumn(board, blocked));
        assertThrows(DomainException.CardBlocked.class, () -> CardWorkflow.cancelColumn(board, blocked));
    }

    @Test
    void cannotBlockTwiceOrInFinalOrCancel() {
        assertThrows(DomainException.InvalidOperation.class,
                () -> CardWorkflow.ensureCanBlock(board, cardIn(10).withBlocked(true)));
        assertThrows(DomainException.InvalidOperation.class, () -> CardWorkflow.ensureCanBlock(board, cardIn(13)));
        assertThrows(DomainException.InvalidOperation.class, () -> CardWorkflow.ensureCanBlock(board, cardIn(14)));
        assertDoesNotThrow(() -> CardWorkflow.ensureCanBlock(board, cardIn(12)));
    }

    @Test
    void unblockRequiresBlockedCard() {
        assertThrows(DomainException.InvalidOperation.class, () -> CardWorkflow.ensureCanUnblock(cardIn(10)));
    }

    @Test
    void blockRequiresReason() {
        assertThrows(DomainException.InvalidCard.class, () -> Block.open(7, T0, "  "));
    }

    @Test
    void unblockRequiresReasonAndNotBeforeBlock() {
        var open = Block.open(7, T0, "Aguardando API");
        assertThrows(DomainException.InvalidCard.class, () -> open.close(T0.plusSeconds(5), ""));
        assertThrows(DomainException.InvalidCard.class, () -> open.close(T0.minusSeconds(1), "ok"));
        var closed = open.close(T0.plusSeconds(60), " liberado ");
        assertEquals("liberado", closed.unblockReason());
        assertThrows(DomainException.InvalidOperation.class, () -> closed.close(T0.plusSeconds(90), "de novo"));
    }

    @Test
    void cardRequiresTitleAndNormalizesDescription() {
        assertThrows(DomainException.InvalidCard.class, () -> new Card(0, 1, 10, " ", "x", T0, false));
        assertTrue(new Card(0, 1, 10, "t", null, T0, false).description().isEmpty());
        assertThrows(DomainException.InvalidCard.class,
                () -> new Card(0, 1, 10, "x".repeat(Card.MAX_TITLE + 1), "", T0, false));
    }

    @Test
    void unknownColumnIsNotFound() {
        assertThrows(DomainException.NotFound.class, () -> CardWorkflow.nextColumn(board, cardIn(99)));
    }
}
