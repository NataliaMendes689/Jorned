package br.com.dio.padroes.erro;

import org.springframework.http.HttpStatus;

public class CepNaoEncontradoException extends RegraVioladaException {

    public CepNaoEncontradoException(String cep) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, "CEP " + cep + " não encontrado");
    }
}
