package br.com.dio.sudoku;

import br.com.dio.sudoku.domain.Puzzle;
import br.com.dio.sudoku.parser.BoardParseException;
import br.com.dio.sudoku.parser.BoardParser;
import br.com.dio.sudoku.service.GameService;
import br.com.dio.sudoku.ui.ConsoleUi;
import br.com.dio.sudoku.ui.GameInput;

import java.util.List;
import java.util.Optional;
import java.util.Scanner;

/** Ponto de entrada: lê os 81 tokens dos argumentos e abre o menu de terminal. */
public final class App {

    private App() {
    }

    public static void main(String[] args) {
        Puzzle puzzle;
        try {
            puzzle = BoardParser.parse(List.of(args));
        } catch (BoardParseException e) {
            System.err.println("Argumentos inválidos: " + e.getMessage());
            System.exit(1);
            return;
        }
        Scanner scanner = new Scanner(System.in);
        GameInput input = () -> scanner.hasNextLine() ? Optional.of(scanner.nextLine()) : Optional.empty();
        new ConsoleUi(new GameService(puzzle), input, System.out::println).run();
    }
}
