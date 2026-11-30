package br.com.dio.sudoku.domain;

/** Resultado da leitura dos argumentos: tabuleiro inicial (só pistas) e o gabarito informado. */
public record Puzzle(Board start, Board reference) {
}
