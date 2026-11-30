package br.com.dio.board;

import br.com.dio.board.application.BoardService;
import br.com.dio.board.application.CardService;
import br.com.dio.board.application.ReportService;
import br.com.dio.board.infrastructure.jdbc.JdbcBoardRepository;
import br.com.dio.board.infrastructure.jdbc.JdbcCardRepository;
import br.com.dio.board.infrastructure.jdbc.JdbcReportQueries;
import br.com.dio.board.infrastructure.jdbc.JdbcTransactionRunner;
import br.com.dio.board.ui.BoardConsole;
import br.com.dio.board.ui.Console;
import org.flywaydb.core.Flyway;

import java.sql.DriverManager;
import java.time.Clock;

/** Composição da aplicação: migra o banco com Flyway e conecta adaptadores JDBC aos casos de uso. */
public final class App {

    private App() {
    }

    public static void main(String[] args) {
        var url = env("BOARD_DB_URL", "jdbc:mysql://localhost:3307/board");
        var user = env("BOARD_DB_USER", "board");
        var password = env("BOARD_DB_PASSWORD", "board");
        Flyway.configure().dataSource(url, user, password).load().migrate();

        var tx = new JdbcTransactionRunner(() -> DriverManager.getConnection(url, user, password));
        var boards = new JdbcBoardRepository(tx);
        var cards = new JdbcCardRepository(tx);
        var clock = Clock.systemUTC();
        new BoardConsole(
                new BoardService(boards, tx),
                new CardService(boards, cards, cards, cards, tx, clock),
                new ReportService(new JdbcReportQueries(tx), tx, clock),
                Console.stdin(), Console.stdout()).run();
    }

    private static String env(String name, String fallback) {
        var value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
