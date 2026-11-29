package br.com.alura.reservasalas.users.exception;

import lombok.Getter;

@Getter
public class AutenticacaoException extends RuntimeException {
    private final boolean requer2fa;

    public AutenticacaoException(String message, boolean requer2fa) {
        super(message);
        this.requer2fa = requer2fa;
    }
}
