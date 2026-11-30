package br.com.dio.sudoku;

import br.com.dio.sudoku.domain.Puzzle;
import br.com.dio.sudoku.parser.BoardParseException;
import br.com.dio.sudoku.parser.BoardParser;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/** Carrega o tabuleiro de exemplo oficial do desafio (sample-board.txt). */
public final class TestData {

    private TestData() {
    }

    public static List<String> sampleTokens() {
        try (InputStream in = TestData.class.getResourceAsStream("/sample-board.txt")) {
            if (in == null) {
                throw new IllegalStateException("sample-board.txt ausente");
            }
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8).trim();
            return Arrays.asList(text.split("\\s+"));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public static Puzzle samplePuzzle() {
        try {
            return BoardParser.parse(sampleTokens());
        } catch (BoardParseException e) {
            throw new IllegalStateException(e);
        }
    }
}
