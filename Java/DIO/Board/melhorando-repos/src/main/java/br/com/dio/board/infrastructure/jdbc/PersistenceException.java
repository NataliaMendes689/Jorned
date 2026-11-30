package br.com.dio.board.infrastructure.jdbc;

import java.sql.SQLException;

/** Falha técnica de acesso a dados, distinta das violações de regra de negócio. */
public final class PersistenceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PersistenceException(SQLException cause) {
        super(cause.getMessage(), cause);
    }
}
