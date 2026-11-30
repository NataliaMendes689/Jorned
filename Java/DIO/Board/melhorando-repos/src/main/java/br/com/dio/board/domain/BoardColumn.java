package br.com.dio.board.domain;

import java.util.Objects;

/** Coluna de um board; {@code id == 0} indica coluna ainda não persistida. */
public record BoardColumn(long id, String name, int order, ColumnKind kind) {

    public BoardColumn {
        Objects.requireNonNull(kind, "kind");
        if (name == null || name.isBlank()) {
            throw new DomainException.InvalidBoard("Nome de coluna obrigatório");
        }
        if (order < 0) {
            throw new DomainException.InvalidBoard("Ordem de coluna negativa");
        }
        name = name.strip();
    }

    public BoardColumn withId(long newId) {
        return new BoardColumn(newId, name, order, kind);
    }
}
