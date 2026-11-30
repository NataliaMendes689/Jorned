package br.com.dio.sudoku;

import br.com.dio.sudoku.domain.Cell;
import br.com.dio.sudoku.domain.Position;
import br.com.dio.sudoku.domain.Puzzle;
import br.com.dio.sudoku.parser.BoardParseException;
import br.com.dio.sudoku.parser.BoardParser;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoardParserTest {

    private static String messageFor(int index, String token) {
        List<String> tokens = new ArrayList<>(TestData.sampleTokens());
        tokens.set(index, token);
        return assertThrows(BoardParseException.class, () -> BoardParser.parse(tokens)).getMessage();
    }

    @Test
    void parsesOfficialSample() {
        Puzzle puzzle = TestData.samplePuzzle();
        assertEquals(81 - 33, puzzle.start().emptyCount());
        assertTrue(puzzle.reference().isFull());
    }

    @Test
    void fixedTokensBecomeGivensAndOthersStayEmpty() {
        Puzzle puzzle = TestData.samplePuzzle();
        assertEquals(new Cell.Given(9), puzzle.start().at(new Position(2, 0)));
        assertInstanceOf(Cell.Empty.class, puzzle.start().at(new Position(0, 0)));
        assertEquals(4, puzzle.reference().at(new Position(0, 0)).value());
    }

    @Test
    void rejectsWrongTokenCount() {
        BoardParseException e = assertThrows(BoardParseException.class, () -> BoardParser.parse(List.of("0,0;4,false")));
        assertEquals("Esperadas 81 posições, recebidas 1", e.getMessage());
    }

    @Test
    void rejectsMissingSemicolon() {
        assertTrue(messageFor(0, "0,0-4,false").contains("use o formato col,linha;valor,fixo"));
    }

    @Test
    void rejectsNonNumericCoordinate() {
        assertTrue(messageFor(3, "a,0;5,false").contains("coluna 'a' não é um número inteiro"));
    }

    @Test
    void rejectsCoordinateOutOfRange() {
        assertTrue(messageFor(3, "9,0;5,false").contains("fora do intervalo 0 a 8"));
    }

    @Test
    void rejectsValueOutOfRange() {
        assertTrue(messageFor(3, "3,0;0,false").contains("valor 0 fora do intervalo 1 a 9"));
    }

    @Test
    void rejectsInvalidFixedFlag() {
        assertTrue(messageFor(3, "3,0;5,talvez").contains("true ou false"));
    }

    @Test
    void rejectsDuplicatedPosition() {
        assertTrue(messageFor(1, "0,0;7,false").contains("posição 0,0 repetida"));
    }
}
