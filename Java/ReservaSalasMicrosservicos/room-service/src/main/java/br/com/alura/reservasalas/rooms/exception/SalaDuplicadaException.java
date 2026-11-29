package br.com.alura.reservasalas.rooms.exception;

public class SalaDuplicadaException extends RuntimeException {
    public SalaDuplicadaException(String nome) {
        super("Ja existe sala cadastrada com nome: " + nome);
    }
}
