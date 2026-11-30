package br.com.dio.board.infrastructure.jdbc;

import br.com.dio.board.application.port.Ports.BlockLine;
import br.com.dio.board.application.port.Ports.ColumnTime;
import br.com.dio.board.application.port.Ports.ReportQueries;

import java.time.Instant;
import java.util.List;

/** Relatórios calculados no banco; intervalos abertos usam o instante informado como fim. */
public final class JdbcReportQueries implements ReportQueries {

    private static final String TIME_IN_COLUMNS = """
            SELECT c.id AS card_id, c.title, bc.sort_order, bc.name AS column_name,
                   SUM(TIMESTAMPDIFF(SECOND, m.entered_at, COALESCE(m.left_at, ?))) AS seconds
              FROM card_movements m
              JOIN cards c ON c.id = m.card_id
              JOIN board_columns bc ON bc.id = m.column_id
             WHERE c.board_id = ?
             GROUP BY c.id, c.title, bc.sort_order, bc.name
             ORDER BY c.id, bc.sort_order""";

    private static final String BLOCKS = """
            SELECT b.card_id, c.title, b.blocked_at, b.block_reason, b.unblocked_at, b.unblock_reason,
                   TIMESTAMPDIFF(SECOND, b.blocked_at, COALESCE(b.unblocked_at, ?)) AS seconds
              FROM blocks b
              JOIN cards c ON c.id = b.card_id
             WHERE c.board_id = ?
             ORDER BY b.blocked_at, b.id""";

    private final Jdbc jdbc;

    public JdbcReportQueries(JdbcTransactionRunner tx) {
        this.jdbc = new Jdbc(tx);
    }

    @Override
    public List<ColumnTime> timeInColumns(long boardId, Instant now) {
        return jdbc.query(TIME_IN_COLUMNS, ps -> {
            Jdbc.setInstant(ps, 1, now);
            ps.setLong(2, boardId);
        }, rs -> new ColumnTime(rs.getLong("card_id"), rs.getString("title"), rs.getInt("sort_order"),
                rs.getString("column_name"), rs.getLong("seconds")));
    }

    @Override
    public List<BlockLine> blocks(long boardId, Instant now) {
        return jdbc.query(BLOCKS, ps -> {
            Jdbc.setInstant(ps, 1, now);
            ps.setLong(2, boardId);
        }, rs -> new BlockLine(rs.getLong("card_id"), rs.getString("title"), Jdbc.getInstant(rs, "blocked_at"),
                rs.getString("block_reason"), Jdbc.getInstant(rs, "unblocked_at"), rs.getString("unblock_reason"),
                rs.getLong("seconds")));
    }
}
