package br.com.dio.board.domain;

import java.util.List;

/** Regras estruturais do board, isoladas para reuso no construtor e nos testes. */
public final class BoardRules {

    public static final int MIN_COLUMNS = 3;

    private BoardRules() {
    }

    /** Espera a lista já ordenada por {@link BoardColumn#order()}. */
    public static void validateColumns(List<BoardColumn> columns) {
        if (columns.size() < MIN_COLUMNS) {
            throw new DomainException.InvalidBoard("O board precisa de pelo menos 3 colunas");
        }
        for (int i = 0; i < columns.size(); i++) {
            var column = columns.get(i);
            if (column.order() != i) {
                throw new DomainException.InvalidBoard("Ordem das colunas deve ser contínua a partir de 0");
            }
            var expected = expectedKind(i, columns.size());
            if (column.kind() != expected) {
                throw new DomainException.InvalidBoard(
                        "Coluna '%s' na posição %d deveria ser %s".formatted(column.name(), i, expected));
            }
        }
    }

    private static ColumnKind expectedKind(int index, int size) {
        if (index == 0) {
            return ColumnKind.INITIAL;
        }
        if (index == size - 1) {
            return ColumnKind.CANCEL;
        }
        if (index == size - 2) {
            return ColumnKind.FINAL;
        }
        return ColumnKind.PENDING;
    }
}
