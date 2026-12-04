package br.com.dio.padroes.erro;

import org.springframework.http.HttpStatus;

public class ClienteNaoEncontradoException extends RegraVioladaException {

    public ClienteNaoEncontradoException(Long id) {
        super(HttpStatus.NOT_FOUND, "Cliente " + id + " não encontrado");
    }
}
