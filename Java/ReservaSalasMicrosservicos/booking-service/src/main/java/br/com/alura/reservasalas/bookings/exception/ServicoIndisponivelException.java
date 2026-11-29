package br.com.alura.reservasalas.bookings.exception;

public class ServicoIndisponivelException extends RuntimeException {
    public ServicoIndisponivelException(String message, Throwable cause) {
        super(message, cause);
    }
}
