package br.com.dio.board.infrastructure.jdbc;

import br.com.dio.board.application.port.Ports.TransactionRunner;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Supplier;

/**
 * Transação explícita por caso de uso: abre uma conexão com auto-commit desligado, expõe-a aos
 * repositórios via {@link #current()} e faz commit ou rollback. Chamadas aninhadas reutilizam a externa.
 */
public final class JdbcTransactionRunner implements TransactionRunner {

    /** Fábrica de conexões (DriverManager, pool, etc.). */
    @FunctionalInterface
    public interface ConnectionFactory {
        Connection open() throws SQLException;
    }

    private final ConnectionFactory factory;
    private final ThreadLocal<Connection> current = new ThreadLocal<>();

    public JdbcTransactionRunner(ConnectionFactory factory) {
        this.factory = factory;
    }

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        if (current.get() != null) {
            return work.get();
        }
        try (var connection = factory.open()) {
            connection.setAutoCommit(false);
            current.set(connection);
            try {
                var result = work.get();
                connection.commit();
                return result;
            } catch (RuntimeException ex) {
                connection.rollback();
                throw ex;
            } finally {
                current.remove();
            }
        } catch (SQLException ex) {
            throw new PersistenceException(ex);
        }
    }

    Connection current() {
        var connection = current.get();
        if (connection == null) {
            throw new IllegalStateException("Repositório JDBC usado fora de transação");
        }
        return connection;
    }
}
