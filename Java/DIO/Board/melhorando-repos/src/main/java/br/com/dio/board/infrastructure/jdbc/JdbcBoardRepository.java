package br.com.dio.board.infrastructure.jdbc;

import br.com.dio.board.application.port.Ports.BoardRepository;
import br.com.dio.board.domain.Board;
import br.com.dio.board.domain.BoardColumn;
import br.com.dio.board.domain.ColumnKind;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Persistência de boards e colunas; exclusão remove dependentes via ON DELETE CASCADE. */
public final class JdbcBoardRepository implements BoardRepository {

    private record Header(long id, String name) {
    }

    private final Jdbc jdbc;

    public JdbcBoardRepository(JdbcTransactionRunner tx) {
        this.jdbc = new Jdbc(tx);
    }

    @Override
    public Board insert(Board board) {
        var id = jdbc.insert("INSERT INTO boards (name) VALUES (?)", ps -> ps.setString(1, board.name()));
        var columns = new ArrayList<BoardColumn>();
        for (var column : board.columns()) {
            var columnId = jdbc.insert(
                    "INSERT INTO board_columns (board_id, name, sort_order, kind) VALUES (?, ?, ?, ?)", ps -> {
                        ps.setLong(1, id);
                        ps.setString(2, column.name());
                        ps.setInt(3, column.order());
                        ps.setString(4, column.kind().name());
                    });
            columns.add(column.withId(columnId));
        }
        return board.withIds(id, columns);
    }

    @Override
    public Optional<Board> findById(long id) {
        return jdbc.queryOne("SELECT id, name FROM boards WHERE id = ?", ps -> ps.setLong(1, id),
                rs -> new Header(rs.getLong("id"), rs.getString("name"))).map(this::load);
    }

    @Override
    public List<Board> findAll() {
        return jdbc.query("SELECT id, name FROM boards ORDER BY id", ps -> { },
                rs -> new Header(rs.getLong("id"), rs.getString("name"))).stream().map(this::load).toList();
    }

    @Override
    public boolean delete(long id) {
        return jdbc.update("DELETE FROM boards WHERE id = ?", ps -> ps.setLong(1, id)) > 0;
    }

    private Board load(Header header) {
        var columns = jdbc.query(
                "SELECT id, name, sort_order, kind FROM board_columns WHERE board_id = ? ORDER BY sort_order",
                ps -> ps.setLong(1, header.id()),
                rs -> new BoardColumn(rs.getLong("id"), rs.getString("name"), rs.getInt("sort_order"),
                        ColumnKind.valueOf(rs.getString("kind"))));
        return new Board(header.id(), header.name(), columns);
    }
}
