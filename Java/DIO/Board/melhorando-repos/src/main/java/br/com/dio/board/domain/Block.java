package br.com.dio.board.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * Registro de bloqueio. Invariante: motivo de bloqueio sempre presente; desbloqueio tem data e motivo
 * juntos, e a data não é anterior ao bloqueio.
 */
public record Block(long id, long cardId, Instant blockedAt, String blockReason,
                    Instant unblockedAt, String unblockReason) {

    public Block {
        Objects.requireNonNull(blockedAt, "blockedAt");
        blockReason = CardWorkflow.requireReason(blockReason, "bloqueio");
        if ((unblockedAt == null) != (unblockReason == null)) {
            throw new DomainException.InvalidCard("Desbloqueio exige data e motivo juntos");
        }
        if (unblockedAt != null) {
            unblockReason = CardWorkflow.requireReason(unblockReason, "desbloqueio");
            if (unblockedAt.isBefore(blockedAt)) {
                throw new DomainException.InvalidCard("Desbloqueio anterior ao bloqueio");
            }
        }
    }

    public static Block open(long cardId, Instant at, String reason) {
        return new Block(0, cardId, at, reason, null, null);
    }

    public boolean isOpen() {
        return unblockedAt == null;
    }

    public Block close(Instant at, String reason) {
        if (!isOpen()) {
            throw new DomainException.InvalidOperation("Bloqueio já encerrado");
        }
        return new Block(id, cardId, blockedAt, blockReason, at, reason);
    }

    public Block withId(long newId) {
        return new Block(newId, cardId, blockedAt, blockReason, unblockedAt, unblockReason);
    }
}
