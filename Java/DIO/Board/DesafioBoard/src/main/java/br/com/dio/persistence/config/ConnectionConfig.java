package br.com.dio.persistence.config;

import lombok.NoArgsConstructor;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import static lombok.AccessLevel.PRIVATE;

/**
 * Abre conexões JDBC com auto-commit desligado; credenciais vêm de BOARD_DB_URL, BOARD_DB_USER e
 * BOARD_DB_PASSWORD, com padrões locais compatíveis com o docker-compose.yml.
 */
@NoArgsConstructor(access = PRIVATE)
public final class ConnectionConfig {

    public static Connection getConnection() throws SQLException {
        var url = env("BOARD_DB_URL", "jdbc:mysql://localhost:3307/board");
        var user = env("BOARD_DB_USER", "board");
        var password = env("BOARD_DB_PASSWORD", "board");
        var connection = DriverManager.getConnection(url, user, password);
        connection.setAutoCommit(false);
        return connection;
    }

    private static String env(final String name, final String fallback) {
        var value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

}
