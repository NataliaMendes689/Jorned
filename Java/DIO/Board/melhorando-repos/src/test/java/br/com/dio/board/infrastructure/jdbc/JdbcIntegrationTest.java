package br.com.dio.board.infrastructure.jdbc;

import br.com.dio.board.MutableClock;
import br.com.dio.board.application.BoardService;
import br.com.dio.board.application.CardService;
import br.com.dio.board.application.ReportService;
import br.com.dio.board.domain.Board;
import br.com.dio.board.domain.DomainException;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.DriverManager;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Adaptadores JDBC + migração Flyway contra H2 em modo MySQL (banco isolado por teste). */
class JdbcIntegrationTest {

    private final MutableClock clock = new MutableClock(Instant.parse("2026-03-10T12:00:00.123456Z"));
    private JdbcTransactionRunner tx;
    private BoardService boards;
    private CardService cards;
    private ReportService reports;

    @BeforeEach
    void setUp() {
        var url = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        Flyway.configure().dataSource(url, "sa", "").load().migrate();
        tx = new JdbcTransactionRunner(() -> DriverManager.getConnection(url, "sa", ""));
        var boardRepo = new JdbcBoardRepository(tx);
        var cardRepo = new JdbcCardRepository(tx);
        boards = new BoardService(boardRepo, tx);
        cards = new CardService(boardRepo, cardRepo, cardRepo, cardRepo, tx, clock);
        reports = new ReportService(new JdbcReportQueries(tx), tx, clock);
    }

    private Board sprint() {
        return boards.create("Sprint", "A fazer", List.of("Fazendo", "Revisão"), "Feito", "Cancelado");
    }

    @Test
    void persistsBoardWithOrderedColumns() {
        var created = sprint();
        var loaded = boards.get(created.id());
        assertEquals(created, loaded);
        assertEquals(List.of("A fazer", "Fazendo", "Revisão", "Feito", "Cancelado"),
                loaded.columns().stream().map(c -> c.name()).toList());
    }

    @Test
    void cardRoundTripKeepsInstantPrecision() {
        var board = sprint();
        var card = cards.create(board.id(), "Migrar banco", "Flyway");
        var loaded = cards.details(card.id()).card();
        assertEquals(card, loaded);
        assertEquals(clock.instant(), loaded.createdAt());
    }

    @Test
    void moveBlockUnblockCancelFlow() {
        var board = sprint();
        var id = cards.create(board.id(), "Tarefa", "").id();
        cards.moveToNext(id);
        cards.block(id, "Aguardando dados");
        assertThrows(DomainException.CardBlocked.class, () -> cards.moveToNext(id));
        cards.unblock(id, "Dados recebidos");
        var cancelled = cards.cancel(id);
        assertEquals(board.cancelColumn().id(), cancelled.columnId());
        assertEquals(1, cards.details(id).blockCount());
    }

    @Test
    void reportQueriesComputeDurationsInSql() {
        var board = sprint();
        var id = cards.create(board.id(), "Tarefa", "").id();
        clock.advance(Duration.ofMinutes(90));
        cards.block(id, "Aguardando aprovação");
        clock.advance(Duration.ofMinutes(15));
        cards.unblock(id, "Aprovado");
        cards.moveToNext(id);
        clock.advance(Duration.ofMinutes(5));

        var times = reports.timeInColumns(board.id());
        assertEquals(2, times.size());
        assertEquals(105 * 60, times.get(0).seconds());
        assertEquals(5 * 60, times.get(1).seconds());

        var blocks = reports.blocks(board.id());
        assertEquals(1, blocks.size());
        assertEquals(15 * 60, blocks.get(0).seconds());
        assertEquals("Aguardando aprovação", blocks.get(0).blockReason());
        assertEquals("Aprovado", blocks.get(0).unblockReason());
    }

    @Test
    void failedUseCaseRollsBack() {
        var board = sprint();
        assertThrows(IllegalStateException.class, () -> tx.run(() -> {
            new JdbcBoardRepository(tx).delete(board.id());
            throw new IllegalStateException("falha simulada");
        }));
        assertEquals(board.id(), boards.get(board.id()).id());
    }

    @Test
    void deleteCascadesToCardsAndHistory() {
        var board = sprint();
        var id = cards.create(board.id(), "Tarefa", "").id();
        cards.block(id, "motivo");
        boards.delete(board.id());
        assertThrows(DomainException.NotFound.class, () -> cards.details(id));
        assertTrue(reports.blocks(board.id()).isEmpty());
    }

    @Test
    void repositoryOutsideTransactionFailsFast() {
        assertThrows(IllegalStateException.class, () -> new JdbcBoardRepository(tx).findAll());
    }
}
