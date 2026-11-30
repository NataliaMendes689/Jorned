package br.com.dio;

import br.com.dio.model.Board;
import br.com.dio.model.BoardFactory;
import br.com.dio.ui.Console;

import java.util.Scanner;

/** Jogo de Sudoku no terminal. Uso: java br.com.dio.Main "0,0;4,false" "1,0;7,true" ... */
public class Main {

    private static final Scanner SCANNER = new Scanner(System.in);
    private static Board board;

    public static void main(String[] args) {
        if (args.length != 81) {
            System.out.println("Informe as 81 posições no formato col,linha;valor,fixo (ex.: 0,0;4,false).");
            return;
        }
        while (true) {
            System.out.println("Selecione uma das opções a seguir");
            System.out.println("1 - Iniciar um novo Jogo");
            System.out.println("2 - Colocar um novo número");
            System.out.println("3 - Remover um número");
            System.out.println("4 - Visualizar jogo atual");
            System.out.println("5 - Verificar status do jogo");
            System.out.println("6 - Limpar jogo");
            System.out.println("7 - Finalizar jogo");
            System.out.println("8 - Sair");
            if (!SCANNER.hasNextInt()) {
                return;
            }
            switch (SCANNER.nextInt()) {
                case 1 -> startGame(args);
                case 2 -> inputNumber();
                case 3 -> removeNumber();
                case 4 -> showCurrentGame();
                case 5 -> showGameStatus();
                case 6 -> clearGame();
                case 7 -> finishGame();
                case 8 -> {
                    return;
                }
                default -> System.out.println("Opção inválida, selecione uma das opções do menu");
            }
        }
    }

    private static void startGame(String[] args) {
        if (board != null) {
            System.out.println("O jogo já foi iniciado");
            return;
        }
        board = BoardFactory.fromArgs(args);
        System.out.println("O jogo está pronto para começar");
    }

    private static void inputNumber() {
        if (isNotStarted()) {
            return;
        }
        int col = readInRange("Informe a coluna em que o número será inserido");
        int row = readInRange("Informe a linha em que o número será inserido");
        int value = readValue("Informe o número que vai entrar na posição [" + col + "," + row + "]");
        if (!board.changeValue(col, row, value)) {
            System.out.println("A posição [" + col + "," + row + "] tem um valor fixo");
        }
    }

    private static void removeNumber() {
        if (isNotStarted()) {
            return;
        }
        int col = readInRange("Informe a coluna do número a remover");
        int row = readInRange("Informe a linha do número a remover");
        if (!board.clearValue(col, row)) {
            System.out.println("A posição [" + col + "," + row + "] tem um valor fixo");
        }
    }

    private static void showCurrentGame() {
        if (isNotStarted()) {
            return;
        }
        System.out.println("Seu jogo se encontra da seguinte forma");
        System.out.print(Console.render(board));
    }

    private static void showGameStatus() {
        if (isNotStarted()) {
            return;
        }
        System.out.println("O jogo atualmente se encontra no status " + board.getStatus().getLabel());
        System.out.println(board.hasErrors() ? "O jogo contém erros" : "O jogo não contém erros");
    }

    private static void clearGame() {
        if (isNotStarted()) {
            return;
        }
        System.out.println("Tem certeza que deseja limpar seu jogo e perder todo seu progresso? (sim/nao)");
        String confirm = SCANNER.next();
        while (!confirm.equalsIgnoreCase("sim") && !confirm.equalsIgnoreCase("nao")) {
            System.out.println("Informe sim ou nao");
            confirm = SCANNER.next();
        }
        if (confirm.equalsIgnoreCase("sim")) {
            board.reset();
        }
    }

    private static void finishGame() {
        if (isNotStarted()) {
            return;
        }
        if (board.gameIsFinished()) {
            System.out.println("Parabéns, você concluiu o jogo");
            System.out.print(Console.render(board));
            board = null;
        } else if (board.hasErrors()) {
            System.out.println("Seu jogo contém erros, verifique seu board e ajuste-o");
        } else {
            System.out.println("Você ainda precisa preencher algum espaço");
        }
    }

    private static boolean isNotStarted() {
        if (board == null) {
            System.out.println("O jogo ainda não foi iniciado");
            return true;
        }
        return false;
    }

    private static int readInRange(String message) {
        System.out.println(message);
        int value = SCANNER.nextInt();
        while (value < 0 || value > 8) {
            System.out.println("Informe um número entre 0 e 8");
            value = SCANNER.nextInt();
        }
        return value;
    }

    private static int readValue(String message) {
        System.out.println(message);
        int value = SCANNER.nextInt();
        while (value < 1 || value > 9) {
            System.out.println("Informe um número entre 1 e 9");
            value = SCANNER.nextInt();
        }
        return value;
    }
}
