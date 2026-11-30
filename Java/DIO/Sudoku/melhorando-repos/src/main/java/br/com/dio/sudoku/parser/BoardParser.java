package br.com.dio.sudoku.parser;

import br.com.dio.sudoku.domain.Board;
import br.com.dio.sudoku.domain.Position;
import br.com.dio.sudoku.domain.Puzzle;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Interpreta tokens no formato {@code col,linha;valor,fixo}. Exige exatamente 81 posições
 * distintas; células fixas viram pistas e as demais ficam vazias no tabuleiro inicial,
 * enquanto o gabarito guarda todos os valores informados.
 */
public final class BoardParser {

    private BoardParser() {
    }

    public static Puzzle parse(List<String> tokens) throws BoardParseException {
        if (tokens.size() != 81) {
            throw new BoardParseException("Esperadas 81 posições, recebidas " + tokens.size());
        }
        Board start = Board.empty();
        Board reference = Board.empty();
        Set<Position> seen = new HashSet<>();
        for (String token : tokens) {
            String[] parts = token.split(";", -1);
            if (parts.length != 2) {
                throw malformed(token);
            }
            String[] coords = parts[0].split(",", -1);
            String[] value = parts[1].split(",", -1);
            if (coords.length != 2 || value.length != 2) {
                throw malformed(token);
            }
            Position position = toPosition(token, coords);
            int number = toInt(token, "valor", value[0]);
            if (number < 1 || number > 9) {
                throw new BoardParseException("Token '" + token + "': valor " + number + " fora do intervalo 1 a 9");
            }
            if (!value[1].equals("true") && !value[1].equals("false")) {
                throw new BoardParseException("Token '" + token + "': o indicador de fixo deve ser true ou false");
            }
            if (!seen.add(position)) {
                throw new BoardParseException("Token '" + token + "': posição " + position.col() + "," + position.row() + " repetida");
            }
            reference = reference.withGiven(position, number);
            if (value[1].equals("true")) {
                start = start.withGiven(position, number);
            }
        }
        return new Puzzle(start, reference);
    }

    private static BoardParseException malformed(String token) {
        return new BoardParseException("Token '" + token + "': use o formato col,linha;valor,fixo");
    }

    private static Position toPosition(String token, String[] coords) throws BoardParseException {
        int col = toInt(token, "coluna", coords[0]);
        int row = toInt(token, "linha", coords[1]);
        if (col < 0 || col > 8 || row < 0 || row > 8) {
            throw new BoardParseException("Token '" + token + "': posição " + col + "," + row + " fora do intervalo 0 a 8");
        }
        return new Position(col, row);
    }

    private static int toInt(String token, String what, String text) throws BoardParseException {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new BoardParseException("Token '" + token + "': " + what + " '" + text + "' não é um número inteiro");
        }
    }
}
