package br.com.dio.board.infrastructure.jdbc;

import br.com.dio.board.application.port.Ports.BlockRepository;
import br.com.dio.board.application.port.Ports.CardRepository;
import br.com.dio.board.application.port.Ports.MovementRepository;
import br.com.dio.board.domain.Block;
import br.com.dio.board.domain.Card;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Persistência do agregado card: dados, histórico de colunas e bloqueios. */
public final class JdbcCardRepository implements CardRepository, MovementRepository, BlockRepository {

    private static final String CARD_COLUMNS = "id, board_id, column_id, title, description, created_at, blocked";

    private final Jdbc jdbc;

    public JdbcCardRepository(JdbcTransactionRunner tx) {
        this.jdbc = new Jdbc(tx);
    }

    @Override
    public Card insert(Card card) {
        var id = jdbc.insert("INSERT INTO cards (board_id, column_id, title, description, created_at, blocked) "
                + "VALUES (?, ?, ?, ?, ?, ?)", ps -> {
                    ps.setLong(1, card.boardId());
                    ps.setLong(2, card.columnId());
                    ps.setString(3, card.title());
                    ps.setString(4, card.description());
                    Jdbc.setInstant(ps, 5, card.createdAt());
                    ps.setBoolean(6, card.blocked());
                });
        return card.withId(id);
    }

    @Override
    public Optional<Card> findCard(long id) {
        return jdbc.queryOne("SELECT " + CARD_COLUMNS + " FROM cards WHERE id = ?", ps -> ps.setLong(1, id),
                JdbcCardRepository::card);
    }

    @Override
    public void update(Card card) {
        jdbc.update("UPDATE cards SET column_id = ?, blocked = ? WHERE id = ?", ps -> {
            ps.setLong(1, card.columnId());
            ps.setBoolean(2, card.blocked());
            ps.setLong(3, card.id());
        });
    }

    @Override
    public List<Card> findByBoard(long boardId) {
        return jdbc.query("SELECT " + CARD_COLUMNS + " FROM cards WHERE board_id = ? ORDER BY id",
                ps -> ps.setLong(1, boardId), JdbcCardRepository::card);
    }

    @Override
    public void open(long cardId, long columnId, Instant enteredAt) {
        jdbc.update("INSERT INTO card_movements (card_id, column_id, entered_at) VALUES (?, ?, ?)", ps -> {
            ps.setLong(1, cardId);
            ps.setLong(2, columnId);
            Jdbc.setInstant(ps, 3, enteredAt);
        });
    }

    @Override
    public void closeOpen(long cardId, Instant leftAt) {
        jdbc.update("UPDATE card_movements SET left_at = ? WHERE card_id = ? AND left_at IS NULL", ps -> {
            Jdbc.setInstant(ps, 1, leftAt);
            ps.setLong(2, cardId);
        });
    }

    @Override
    public Block insert(Block block) {
        var id = jdbc.insert("INSERT INTO blocks (card_id, blocked_at, block_reason) VALUES (?, ?, ?)", ps -> {
            ps.setLong(1, block.cardId());
            Jdbc.setInstant(ps, 2, block.blockedAt());
            ps.setString(3, block.blockReason());
        });
        return block.withId(id);
    }

    @Override
    public Optional<Block> findOpen(long cardId) {
        return jdbc.queryOne("SELECT id, card_id, blocked_at, block_reason, unblocked_at, unblock_reason "
                        + "FROM blocks WHERE card_id = ? AND unblocked_at IS NULL", ps -> ps.setLong(1, cardId),
                rs -> new Block(rs.getLong("id"), rs.getLong("card_id"), Jdbc.getInstant(rs, "blocked_at"),
                        rs.getString("block_reason"), Jdbc.getInstant(rs, "unblocked_at"),
                        rs.getString("unblock_reason")));
    }

    @Override
    public void close(Block block) {
        jdbc.update("UPDATE blocks SET unblocked_at = ?, unblock_reason = ? WHERE id = ?", ps -> {
            Jdbc.setInstant(ps, 1, block.unblockedAt());
            ps.setString(2, block.unblockReason());
            ps.setLong(3, block.id());
        });
    }

    @Override
    public int countByCard(long cardId) {
        return jdbc.queryOne("SELECT COUNT(*) AS total FROM blocks WHERE card_id = ?", ps -> ps.setLong(1, cardId),
                rs -> rs.getInt("total")).orElse(0);
    }

    private static Card card(ResultSet rs) throws SQLException {
        return new Card(rs.getLong("id"), rs.getLong("board_id"), rs.getLong("column_id"), rs.getString("title"),
                rs.getString("description"), Jdbc.getInstant(rs, "created_at"), rs.getBoolean("blocked"));
    }
}
