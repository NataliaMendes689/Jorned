package br.com.dio.board.domain;

import java.time.Instant;
import java.util.Objects;

/** Card imutável; {@code id == 0} indica card ainda não persistido. */
public record Card(long id, long boardId, long columnId, String title, String description,
                   Instant createdAt, boolean blocked) {

    public static final int MAX_TITLE = 255;

    public Card {
        Objects.requireNonNull(createdAt, "createdAt");
        if (title == null || title.isBlank()) {
            throw new DomainException.InvalidCard("Título do card obrigatório");
        }
        title = title.strip();
        if (title.length() > MAX_TITLE) {
            throw new DomainException.InvalidCard("Título do card excede " + MAX_TITLE + " caracteres");
        }
        description = description == null ? "" : description.strip();
    }

    public Card withId(long newId) {
        return new Card(newId, boardId, columnId, title, description, createdAt, blocked);
    }

    public Card movedTo(long newColumnId) {
        return new Card(id, boardId, newColumnId, title, description, createdAt, blocked);
    }

    public Card withBlocked(boolean value) {
        return new Card(id, boardId, columnId, title, description, createdAt, value);
    }
}
