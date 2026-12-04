package br.com.dio.padroes.erro;

import org.springframework.http.HttpStatus;

public class RegraVioladaException extends RuntimeException {

    private final HttpStatus status;

    public RegraVioladaException(HttpStatus status, String mensagem) {
        super(mensagem);
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
