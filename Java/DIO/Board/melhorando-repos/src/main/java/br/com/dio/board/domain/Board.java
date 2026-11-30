package br.com.dio.board.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Board imutável. Invariante: colunas ordenadas 0..n-1 com exatamente uma INITIAL (primeira),
 * zero ou mais PENDING, uma FINAL (penúltima) e uma CANCEL (última).
 */
public record Board(long id, String name, List<BoardColumn> columns) {

    public Board {
        if (name == null || name.isBlank()) {
            throw new DomainException.InvalidBoard("Nome do board obrigatório");
        }
        name = name.strip();
        columns = columns.stream().sorted(Comparator.comparingInt(BoardColumn::order)).toList();
        BoardRules.validateColumns(columns);
    }

    /** Monta um board novo na ordem oficial: inicial, pendentes, final e cancelamento. */
    public static Board create(String name, String initial, List<String> pendings, String finalName, String cancel) {
        var columns = new ArrayList<BoardColumn>();
        columns.add(new BoardColumn(0, initial, 0, ColumnKind.INITIAL));
        for (var pending : pendings) {
            columns.add(new BoardColumn(0, pending, columns.size(), ColumnKind.PENDING));
        }
        columns.add(new BoardColumn(0, finalName, columns.size(), ColumnKind.FINAL));
        columns.add(new BoardColumn(0, cancel, columns.size(), ColumnKind.CANCEL));
        return new Board(0, name, columns);
    }

    public Board withIds(long newId, List<BoardColumn> persistedColumns) {
        return new Board(newId, name, persistedColumns);
    }

    public BoardColumn initialColumn() {
        return columns.getFirst();
    }

    public BoardColumn cancelColumn() {
        return columns.getLast();
    }

    public BoardColumn column(long columnId) {
        return columns.stream().filter(c -> c.id() == columnId).findFirst()
                .orElseThrow(() -> new DomainException.NotFound("Coluna", columnId));
    }

    /** Coluna imediatamente seguinte na ordem; não existe após a CANCEL. */
    public BoardColumn next(BoardColumn current) {
        var index = columns.indexOf(current);
        if (index < 0 || index + 1 >= columns.size()) {
            throw new DomainException.InvalidOperation("Não há próxima coluna após " + current.name());
        }
        return columns.get(index + 1);
    }
}
