package br.com.dio.board.application;

import br.com.dio.board.application.port.Ports.BlockRepository;
import br.com.dio.board.application.port.Ports.BoardRepository;
import br.com.dio.board.application.port.Ports.CardRepository;
import br.com.dio.board.application.port.Ports.MovementRepository;
import br.com.dio.board.application.port.Ports.TransactionRunner;
import br.com.dio.board.domain.Block;
import br.com.dio.board.domain.Board;
import br.com.dio.board.domain.BoardColumn;
import br.com.dio.board.domain.Card;
import br.com.dio.board.domain.CardWorkflow;
import br.com.dio.board.domain.DomainException;

import java.time.Clock;
import java.util.List;

/**
 * Casos de uso de card. Cada operação roda numa transação e mantém o histórico de movimentação
 * (intervalo aberto na coluna atual) e de bloqueios consistente com o estado do card.
 */
public final class CardService {

    private final BoardRepository boards;
    private final CardRepository cards;
    private final MovementRepository movements;
    private final BlockRepository blocks;
    private final TransactionRunner tx;
    private final Clock clock;

    public CardService(BoardRepository boards, CardRepository cards, MovementRepository movements,
                       BlockRepository blocks, TransactionRunner tx, Clock clock) {
        this.boards = boards;
        this.cards = cards;
        this.movements = movements;
        this.blocks = blocks;
        this.tx = tx;
        this.clock = clock;
    }

    /** Visão de leitura de um card com coluna atual e histórico de bloqueios. */
    public record CardDetails(Card card, BoardColumn column, int blockCount, String currentBlockReason) {
    }

    public Card create(long boardId, String title, String description) {
        return tx.inTransaction(() -> {
            var board = board(boardId);
            var now = clock.instant();
            var card = cards.insert(new Card(0, boardId, board.initialColumn().id(), title, description, now, false));
            movements.open(card.id(), card.columnId(), now);
            return card;
        });
    }

    public Card moveToNext(long cardId) {
        return tx.inTransaction(() -> {
            var card = card(cardId);
            return moveTo(card, CardWorkflow.nextColumn(board(card.boardId()), card));
        });
    }

    public Card cancel(long cardId) {
        return tx.inTransaction(() -> {
            var card = card(cardId);
            return moveTo(card, CardWorkflow.cancelColumn(board(card.boardId()), card));
        });
    }

    public void block(long cardId, String reason) {
        tx.run(() -> {
            var card = card(cardId);
            CardWorkflow.ensureCanBlock(board(card.boardId()), card);
            blocks.insert(Block.open(cardId, clock.instant(), reason));
            cards.update(card.withBlocked(true));
        });
    }

    public void unblock(long cardId, String reason) {
        tx.run(() -> {
            var card = card(cardId);
            CardWorkflow.ensureCanUnblock(card);
            var open = blocks.findOpen(cardId)
                    .orElseThrow(() -> new DomainException.InvalidOperation("Bloqueio aberto não encontrado"));
            blocks.close(open.close(clock.instant(), reason));
            cards.update(card.withBlocked(false));
        });
    }

    public CardDetails details(long cardId) {
        return tx.inTransaction(() -> {
            var card = card(cardId);
            var column = board(card.boardId()).column(card.columnId());
            var reason = blocks.findOpen(cardId).map(Block::blockReason).orElse(null);
            return new CardDetails(card, column, blocks.countByCard(cardId), reason);
        });
    }

    public List<Card> cardsOf(long boardId) {
        return tx.inTransaction(() -> cards.findByBoard(boardId));
    }

    private Card moveTo(Card card, BoardColumn target) {
        var now = clock.instant();
        movements.closeOpen(card.id(), now);
        movements.open(card.id(), target.id(), now);
        var moved = card.movedTo(target.id());
        cards.update(moved);
        return moved;
    }

    private Board board(long id) {
        return boards.findById(id).orElseThrow(() -> new DomainException.NotFound("Board", id));
    }

    private Card card(long id) {
        return cards.findCard(id).orElseThrow(() -> new DomainException.NotFound("Card", id));
    }
}
