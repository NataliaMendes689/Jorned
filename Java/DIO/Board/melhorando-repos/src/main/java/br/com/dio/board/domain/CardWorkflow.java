package br.com.dio.board.domain;

/**
 * Regras de movimentação: só avança para a coluna seguinte, cancela a partir de qualquer coluna
 * exceto a final, e card bloqueado não se move. Bloqueio só em colunas INITIAL/PENDING.
 */
public final class CardWorkflow {

    public static final int MAX_REASON = 255;

    private CardWorkflow() {
    }

    public static BoardColumn nextColumn(Board board, Card card) {
        var current = board.column(card.columnId());
        ensureActive(card, current);
        return board.next(current);
    }

    public static BoardColumn cancelColumn(Board board, Card card) {
        var current = board.column(card.columnId());
        ensureActive(card, current);
        return board.cancelColumn();
    }

    public static void ensureCanBlock(Board board, Card card) {
        if (card.blocked()) {
            throw new DomainException.InvalidOperation("O card " + card.id() + " já está bloqueado");
        }
        var kind = board.column(card.columnId()).kind();
        if (kind == ColumnKind.FINAL || kind == ColumnKind.CANCEL) {
            throw new DomainException.InvalidOperation(
                    "O card " + card.id() + " está em coluna " + kind + " e não pode ser bloqueado");
        }
    }

    public static void ensureCanUnblock(Card card) {
        if (!card.blocked()) {
            throw new DomainException.InvalidOperation("O card " + card.id() + " não está bloqueado");
        }
    }

    static String requireReason(String reason, String what) {
        if (reason == null || reason.isBlank()) {
            throw new DomainException.InvalidCard("Motivo de " + what + " obrigatório");
        }
        var stripped = reason.strip();
        if (stripped.length() > MAX_REASON) {
            throw new DomainException.InvalidCard("Motivo de " + what + " excede " + MAX_REASON + " caracteres");
        }
        return stripped;
    }

    private static void ensureActive(Card card, BoardColumn current) {
        if (card.blocked()) {
            throw new DomainException.CardBlocked(card.id());
        }
        switch (current.kind()) {
            case FINAL -> throw new DomainException.CardFinished(card.id());
            case CANCEL -> throw new DomainException.InvalidOperation("O card " + card.id() + " já está cancelado");
            case INITIAL, PENDING -> { }
        }
    }
}
