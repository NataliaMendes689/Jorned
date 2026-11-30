package br.com.dio.board.infrastructure.memory;

import br.com.dio.board.application.port.Ports.BlockLine;
import br.com.dio.board.application.port.Ports.BlockRepository;
import br.com.dio.board.application.port.Ports.BoardRepository;
import br.com.dio.board.application.port.Ports.CardRepository;
import br.com.dio.board.application.port.Ports.ColumnTime;
import br.com.dio.board.application.port.Ports.MovementRepository;
import br.com.dio.board.application.port.Ports.ReportQueries;
import br.com.dio.board.application.port.Ports.TransactionRunner;
import br.com.dio.board.domain.Block;
import br.com.dio.board.domain.Board;
import br.com.dio.board.domain.BoardColumn;
import br.com.dio.board.domain.Card;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/** Adaptador em memória de todas as portas, para testes rápidos e execução sem banco. */
public final class InMemoryStore implements BoardRepository, CardRepository, MovementRepository,
        BlockRepository, ReportQueries, TransactionRunner {

    private record Movement(long cardId, long columnId, Instant enteredAt, Instant leftAt) {
    }

    private final Map<Long, Board> boards = new LinkedHashMap<>();
    private final Map<Long, Card> cards = new LinkedHashMap<>();
    private final Map<Long, Block> blocks = new LinkedHashMap<>();
    private final List<Movement> movements = new ArrayList<>();
    private long sequence;

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        return work.get();
    }

    @Override
    public Board insert(Board board) {
        var id = ++sequence;
        var columns = board.columns().stream().map(c -> c.withId(++sequence)).toList();
        var saved = board.withIds(id, columns);
        boards.put(saved.id(), saved);
        return saved;
    }

    @Override
    public Optional<Board> findById(long id) {
        return Optional.ofNullable(boards.get(id));
    }

    @Override
    public List<Board> findAll() {
        return List.copyOf(boards.values());
    }

    @Override
    public boolean delete(long id) {
        if (boards.remove(id) == null) {
            return false;
        }
        var cardIds = cards.values().stream().filter(c -> c.boardId() == id).map(Card::id).toList();
        cardIds.forEach(cards::remove);
        blocks.values().removeIf(b -> cardIds.contains(b.cardId()));
        movements.removeIf(m -> cardIds.contains(m.cardId()));
        return true;
    }

    @Override
    public Card insert(Card card) {
        var saved = card.withId(++sequence);
        cards.put(saved.id(), saved);
        return saved;
    }

    @Override
    public Optional<Card> findCard(long id) {
        return Optional.ofNullable(cards.get(id));
    }

    @Override
    public void update(Card card) {
        cards.put(card.id(), card);
    }

    @Override
    public List<Card> findByBoard(long boardId) {
        return cards.values().stream().filter(c -> c.boardId() == boardId).toList();
    }

    @Override
    public void open(long cardId, long columnId, Instant enteredAt) {
        movements.add(new Movement(cardId, columnId, enteredAt, null));
    }

    @Override
    public void closeOpen(long cardId, Instant leftAt) {
        movements.replaceAll(m -> m.cardId() == cardId && m.leftAt() == null
                ? new Movement(m.cardId(), m.columnId(), m.enteredAt(), leftAt) : m);
    }

    @Override
    public Block insert(Block block) {
        var saved = block.withId(++sequence);
        blocks.put(saved.id(), saved);
        return saved;
    }

    @Override
    public Optional<Block> findOpen(long cardId) {
        return blocks.values().stream().filter(b -> b.cardId() == cardId && b.isOpen()).findFirst();
    }

    @Override
    public void close(Block block) {
        blocks.put(block.id(), block);
    }

    @Override
    public int countByCard(long cardId) {
        return (int) blocks.values().stream().filter(b -> b.cardId() == cardId).count();
    }

    @Override
    public List<ColumnTime> timeInColumns(long boardId, Instant now) {
        var board = boards.get(boardId);
        if (board == null) {
            return List.of();
        }
        var totals = new LinkedHashMap<List<Long>, Long>();
        for (var m : movements) {
            var card = cards.get(m.cardId());
            if (card != null && card.boardId() == boardId) {
                var end = m.leftAt() == null ? now : m.leftAt();
                totals.merge(List.of(m.cardId(), m.columnId()),
                        Duration.between(m.enteredAt(), end).toSeconds(), Long::sum);
            }
        }
        return totals.entrySet().stream().map(e -> {
            var card = cards.get(e.getKey().get(0));
            BoardColumn column = board.column(e.getKey().get(1));
            return new ColumnTime(card.id(), card.title(), column.order(), column.name(), e.getValue());
        }).sorted(Comparator.comparingLong(ColumnTime::cardId).thenComparingInt(ColumnTime::columnOrder)).toList();
    }

    @Override
    public List<BlockLine> blocks(long boardId, Instant now) {
        return blocks.values().stream()
                .filter(b -> cards.containsKey(b.cardId()) && cards.get(b.cardId()).boardId() == boardId)
                .map(b -> new BlockLine(b.cardId(), cards.get(b.cardId()).title(), b.blockedAt(), b.blockReason(),
                        b.unblockedAt(), b.unblockReason(),
                        Duration.between(b.blockedAt(), b.isOpen() ? now : b.unblockedAt()).toSeconds()))
                .toList();
    }
}
