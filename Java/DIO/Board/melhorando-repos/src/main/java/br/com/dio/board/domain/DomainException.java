package br.com.dio.board.domain;

/** Raiz das violações de regra de negócio; a UI exibe a mensagem e segue no menu. */
public abstract sealed class DomainException extends RuntimeException
        permits DomainException.InvalidBoard, DomainException.InvalidCard, DomainException.NotFound,
                DomainException.CardBlocked, DomainException.CardFinished, DomainException.InvalidOperation {

    private static final long serialVersionUID = 1L;

    protected DomainException(String message) {
        super(message);
    }

    /** Estrutura de board/colunas inválida. */
    public static final class InvalidBoard extends DomainException {
        private static final long serialVersionUID = 1L;
        public InvalidBoard(String message) { super(message); }
    }

    /** Dados de card inválidos (título, descrição, motivos). */
    public static final class InvalidCard extends DomainException {
        private static final long serialVersionUID = 1L;
        public InvalidCard(String message) { super(message); }
    }

    /** Entidade inexistente. */
    public static final class NotFound extends DomainException {
        private static final long serialVersionUID = 1L;
        public NotFound(String entity, long id) { super(entity + " " + id + " não encontrado"); }
    }

    /** Card bloqueado não pode ser movido nem cancelado. */
    public static final class CardBlocked extends DomainException {
        private static final long serialVersionUID = 1L;
        public CardBlocked(long cardId) { super("O card " + cardId + " está bloqueado; desbloqueie antes"); }
    }

    /** Card na coluna final não sai mais dela. */
    public static final class CardFinished extends DomainException {
        private static final long serialVersionUID = 1L;
        public CardFinished(long cardId) { super("O card " + cardId + " já está finalizado"); }
    }

    /** Operação incompatível com o estado atual do card. */
    public static final class InvalidOperation extends DomainException {
        private static final long serialVersionUID = 1L;
        public InvalidOperation(String message) { super(message); }
    }
}
