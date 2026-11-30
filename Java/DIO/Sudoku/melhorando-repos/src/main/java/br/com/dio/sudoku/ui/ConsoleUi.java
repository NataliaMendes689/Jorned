package br.com.dio.sudoku.ui;

import br.com.dio.sudoku.domain.Conflict;
import br.com.dio.sudoku.domain.Position;
import br.com.dio.sudoku.service.GameService;

import java.util.Optional;

/** Menu de terminal sobre as portas {@link GameInput}/{@link GameOutput}; delega as regras ao serviço. */
public final class ConsoleUi {

    private final GameService game;
    private final GameInput in;
    private final GameOutput out;

    public ConsoleUi(GameService game, GameInput in, GameOutput out) {
        this.game = game;
        this.in = in;
        this.out = out;
    }

    public void run() {
        while (true) {
            printMenu();
            Optional<String> line = in.nextLine();
            if (line.isEmpty()) {
                return;
            }
            String option = line.get().trim();
            if (option.equals("8")) {
                return;
            }
            try {
                dispatch(option);
            } catch (IllegalStateException | IllegalArgumentException e) {
                out.println(e.getMessage());
            }
        }
    }

    private void dispatch(String option) {
        switch (option) {
            case "1" -> startGame();
            case "2" -> placeNumber();
            case "3" -> removeNumber();
            case "4" -> showBoard();
            case "5" -> showStatus();
            case "6" -> clearGame();
            case "7" -> finishGame();
            case "9" -> showHint();
            default -> out.println("Opção inválida, selecione uma das opções do menu");
        }
    }

    private void printMenu() {
        out.println("Selecione uma das opções a seguir");
        out.println("1 - Iniciar um novo jogo");
        out.println("2 - Colocar um novo número");
        out.println("3 - Remover um número");
        out.println("4 - Visualizar jogo atual");
        out.println("5 - Verificar status do jogo");
        out.println("6 - Limpar jogo");
        out.println("7 - Finalizar jogo");
        out.println("8 - Sair");
        out.println("9 - Pedir uma dica");
    }

    private void startGame() {
        game.start();
        out.println("O jogo está pronto para começar");
    }

    private void placeNumber() {
        requireStarted();
        int col = readNumber("Informe a coluna (0 a 8)", 0, 8);
        int row = readNumber("Informe a linha (0 a 8)", 0, 8);
        int value = readNumber("Informe o número (1 a 9) para a posição [" + col + "," + row + "]", 1, 9);
        game.place(new Position(col, row), value);
    }

    private void removeNumber() {
        requireStarted();
        int col = readNumber("Informe a coluna (0 a 8)", 0, 8);
        int row = readNumber("Informe a linha (0 a 8)", 0, 8);
        game.remove(new Position(col, row));
    }

    private void showBoard() {
        out.println("Seu jogo se encontra da seguinte forma");
        out.println(BoardRenderer.render(game.board()));
    }

    private void showStatus() {
        out.println("O jogo atualmente se encontra no status " + game.status().label());
        var conflicts = game.conflicts();
        if (conflicts.isEmpty()) {
            out.println("O jogo não contém erros");
            return;
        }
        out.println("O jogo contém erros");
        for (Conflict c : conflicts) {
            out.println("  " + describe(c));
        }
    }

    private void clearGame() {
        requireStarted();
        out.println("Tem certeza que deseja limpar seu jogo e perder todo seu progresso? (sim/nao)");
        Optional<String> answer = in.nextLine();
        while (answer.isPresent() && !isYesNo(answer.get())) {
            out.println("Informe sim ou nao");
            answer = in.nextLine();
        }
        if (answer.isPresent() && answer.get().trim().equalsIgnoreCase("sim")) {
            game.reset();
        }
    }

    private void finishGame() {
        if (game.finish()) {
            out.println("Parabéns, você concluiu o jogo");
        } else if (!game.conflicts().isEmpty()) {
            out.println("Seu jogo contém erros, verifique seu board e ajuste-o");
        } else {
            out.println("Você ainda precisa preencher algum espaço");
        }
    }

    private void showHint() {
        game.hint().ifPresentOrElse(
                h -> out.println("Dica: coloque " + h.value() + " na posição [" + h.position().col() + "," + h.position().row() + "]"),
                () -> out.println("Não há dica disponível para o estado atual"));
    }

    private void requireStarted() {
        if (!game.isStarted()) {
            throw new IllegalStateException("O jogo ainda não foi iniciado");
        }
    }

    private int readNumber(String prompt, int min, int max) {
        out.println(prompt);
        while (true) {
            Optional<String> line = in.nextLine();
            if (line.isEmpty()) {
                throw new IllegalStateException("Entrada encerrada");
            }
            try {
                int value = Integer.parseInt(line.get().trim());
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException e) {
                out.println("Valor não numérico: " + line.get().trim());
            }
            out.println("Informe um número entre " + min + " e " + max);
        }
    }

    private static boolean isYesNo(String text) {
        String t = text.trim();
        return t.equalsIgnoreCase("sim") || t.equalsIgnoreCase("nao");
    }

    private static String describe(Conflict c) {
        String unit = switch (c.unit()) {
            case ROW -> "linha";
            case COLUMN -> "coluna";
            case BOX -> "bloco";
        };
        return "Valor " + c.value() + " repetido na " + unit + " " + c.index();
    }
}
