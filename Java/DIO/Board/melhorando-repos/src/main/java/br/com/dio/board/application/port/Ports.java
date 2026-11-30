package br.com.dio.board.application.port;

import br.com.dio.board.domain.Block;
import br.com.dio.board.domain.Board;
import br.com.dio.board.domain.Card;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** Portas de saída da aplicação; implementadas por adaptadores JDBC e em memória. */
public final class Ports {

    private Ports() {
    }

    /** Delimita uma unidade de trabalho atômica (commit ao terminar, rollback em exceção). */
    public interface TransactionRunner {
        <T> T inTransaction(Supplier<T> work);

        default void run(Runnable work) {
            inTransaction(() -> {
                work.run();
                return null;
            });
        }
    }

    public interface BoardRepository {
        Board insert(Board board);

        Optional<Board> findById(long id);

        List<Board> findAll();

        boolean delete(long id);
    }

    public interface CardRepository {
        Card insert(Card card);

        Optional<Card> findCard(long id);

        void update(Card card);

        List<Card> findByBoard(long boardId);
    }

    /** Histórico de passagem por colunas: no máximo um intervalo aberto por card. */
    public interface MovementRepository {
        void open(long cardId, long columnId, Instant enteredAt);

        void closeOpen(long cardId, Instant leftAt);
    }

    public interface BlockRepository {
        Block insert(Block block);

        Optional<Block> findOpen(long cardId);

        void close(Block block);

        int countByCard(long cardId);
    }

    /** Consultas de relatório; intervalos abertos são medidos até {@code now}. */
    public interface ReportQueries {
        List<ColumnTime> timeInColumns(long boardId, Instant now);

        List<BlockLine> blocks(long boardId, Instant now);
    }

    public record ColumnTime(long cardId, String cardTitle, int columnOrder, String columnName, long seconds) {
    }

    public record BlockLine(long cardId, String cardTitle, Instant blockedAt, String blockReason,
                            Instant unblockedAt, String unblockReason, long seconds) {
    }
}
