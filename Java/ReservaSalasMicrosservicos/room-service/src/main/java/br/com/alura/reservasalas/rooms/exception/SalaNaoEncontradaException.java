package br.com.alura.reservasalas.rooms.exception;

public class SalaNaoEncontradaException extends RuntimeException {
    public SalaNaoEncontradaException(Long id) {
        super("Sala nao encontrada: " + id);
    }
}
