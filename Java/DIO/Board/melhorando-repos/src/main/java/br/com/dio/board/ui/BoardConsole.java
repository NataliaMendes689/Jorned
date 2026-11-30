package br.com.dio.board.ui;

import br.com.dio.board.application.BoardService;
import br.com.dio.board.application.CardService;
import br.com.dio.board.application.ReportService;
import br.com.dio.board.domain.Board;
import br.com.dio.board.domain.DomainException;

import java.util.ArrayList;

/**
 * Menus do desafio sobre as portas {@link Console.Input}/{@link Console.Output}. Erros de domínio
 * viram mensagens e o menu continua; fim da entrada encerra a aplicação.
 */
public final class BoardConsole {

    private static final class EndOfInput extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }

    private final BoardService boards;
    private final CardService cards;
    private final ReportService reports;
    private final Console.Input in;
    private final Console.Output out;

    public BoardConsole(BoardService boards, CardService cards, ReportService reports,
                        Console.Input in, Console.Output out) {
        this.boards = boards;
        this.cards = cards;
        this.reports = reports;
        this.in = in;
        this.out = out;
    }

    public void run() {
        out.println("Bem-vindo ao gerenciador de boards");
        try {
            while (mainMenu()) {
                // repete até sair
            }
        } catch (EndOfInput ignored) {
            // fim da entrada encerra normalmente
        }
        out.println("Até logo!");
    }

    private boolean mainMenu() {
        out.println("1 - Criar board | 2 - Selecionar board | 3 - Excluir board | 4 - Listar boards | 0 - Sair");
        var option = ask("Opção");
        return guarded(() -> switch (option) {
            case "1" -> { createBoard(); yield true; }
            case "2" -> boardMenu(boards.get(askLong("Id do board")));
            case "3" -> { var id = askLong("Id do board"); boards.delete(id); out.println("Board " + id + " excluído"); yield true; }
            case "4" -> { boards.list().forEach(b -> out.println(b.id() + " - " + b.name())); yield true; }
            case "0" -> false;
            default -> { out.println("Opção inválida"); yield true; }
        });
    }

    private void createBoard() {
        var name = ask("Nome do board");
        var initial = ask("Nome da coluna inicial");
        var pendingCount = (int) askLong("Quantas colunas pendentes");
        var pendings = new ArrayList<String>();
        for (int i = 1; i <= pendingCount; i++) {
            pendings.add(ask("Nome da coluna pendente " + i));
        }
        var finalName = ask("Nome da coluna final");
        var cancel = ask("Nome da coluna de cancelamento");
        var board = boards.create(name, initial, pendings, finalName, cancel);
        out.println("Board criado com id " + board.id());
    }

    private boolean boardMenu(Board board) {
        out.println("Board " + board.id() + " - " + board.name());
        while (true) {
            out.println("1 - Criar card | 2 - Mover card | 3 - Bloquear | 4 - Desbloquear | 5 - Cancelar"
                    + " | 6 - Ver board | 7 - Ver coluna | 8 - Ver card | 9 - Tempo por coluna"
                    + " | 10 - Bloqueios | 11 - Voltar | 0 - Sair");
            var option = ask("Opção");
            if (option.equals("11")) {
                return true;
            }
            if (option.equals("0")) {
                return false;
            }
            guarded(() -> {
                boardOption(board, option);
                return true;
            });
        }
    }

    private void boardOption(Board board, String option) {
        switch (option) {
            case "1" -> out.println("Card criado com id "
                    + cards.create(board.id(), ask("Título"), ask("Descrição")).id());
            case "2" -> {
                var card = cards.moveToNext(askLong("Id do card"));
                out.println("Card " + card.id() + " movido para " + board.column(card.columnId()).name());
            }
            case "3" -> { cards.block(askLong("Id do card"), ask("Motivo do bloqueio")); out.println("Card bloqueado"); }
            case "4" -> { cards.unblock(askLong("Id do card"), ask("Motivo do desbloqueio")); out.println("Card desbloqueado"); }
            case "5" -> out.println("Card " + cards.cancel(askLong("Id do card")).id() + " cancelado");
            case "6" -> showBoard(board);
            case "7" -> showColumn(board, askLong("Id da coluna"));
            case "8" -> showCard(askLong("Id do card"));
            case "9" -> reports.timeInColumns(board.id()).forEach(t -> out.println("Card %d [%s] em %s: %s"
                    .formatted(t.cardId(), t.cardTitle(), t.columnName(), ReportService.format(t.seconds()))));
            case "10" -> reports.blocks(board.id()).forEach(b -> out.println(
                    "Card %d [%s] bloqueado por %s | motivo: %s | desbloqueio: %s".formatted(b.cardId(), b.cardTitle(),
                            ReportService.format(b.seconds()), b.blockReason(),
                            b.unblockReason() == null ? "(em aberto)" : b.unblockReason())));
            default -> out.println("Opção inválida");
        }
    }

    private void showBoard(Board board) {
        var all = cards.cardsOf(board.id());
        out.println("Board [" + board.id() + ", " + board.name() + "]");
        for (var column : board.columns()) {
            var count = all.stream().filter(c -> c.columnId() == column.id()).count();
            out.println("  Coluna %d [%s] %s: %d card(s)".formatted(column.id(), column.name(), column.kind(), count));
        }
    }

    private void showColumn(Board board, long columnId) {
        var column = board.column(columnId);
        out.println("Coluna " + column.name() + " (" + column.kind() + ")");
        cards.cardsOf(board.id()).stream().filter(c -> c.columnId() == columnId).forEach(c -> out.println(
                "  Card %d - %s%s".formatted(c.id(), c.title(), c.blocked() ? " [BLOQUEADO]" : "")));
    }

    private void showCard(long cardId) {
        var details = cards.details(cardId);
        var card = details.card();
        out.println("Card %d - %s".formatted(card.id(), card.title()));
        out.println("  Descrição: " + card.description());
        out.println("  Criado em: " + card.createdAt());
        out.println("  Coluna: " + details.column().name());
        out.println(card.blocked() ? "  Bloqueado: " + details.currentBlockReason() : "  Não está bloqueado");
        out.println("  Bloqueios registrados: " + details.blockCount());
    }

    private boolean guarded(java.util.function.BooleanSupplier action) {
        try {
            return action.getAsBoolean();
        } catch (DomainException ex) {
            out.println("Erro: " + ex.getMessage());
            return true;
        }
    }

    private String ask(String prompt) {
        out.println(prompt + ":");
        return in.readLine().map(String::strip).orElseThrow(EndOfInput::new);
    }

    private long askLong(String prompt) {
        var value = ask(prompt);
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ex) {
            throw new DomainException.InvalidOperation("Número inválido: " + value);
        }
    }
}
