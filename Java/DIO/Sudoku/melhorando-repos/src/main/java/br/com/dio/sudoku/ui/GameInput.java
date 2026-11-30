package br.com.dio.sudoku.ui;

import java.util.Optional;

/** Porta de entrada: devolve a próxima linha digitada ou vazio no fim da entrada. */
public interface GameInput {
    Optional<String> nextLine();
}
