package br.com.dio.sudoku.parser;

/** Erro de formato nos argumentos; a mensagem aponta o token e o motivo. */
public final class BoardParseException extends Exception {

    private static final long serialVersionUID = 1L;

    public BoardParseException(String message) {
        super(message);
    }
}
