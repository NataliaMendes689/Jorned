package br.com.dio.padroes.validacao;

import org.springframework.http.HttpStatus;

import br.com.dio.padroes.erro.RegraVioladaException;

public class CepFormatoRegra extends RegraCliente {

    @Override
    protected void verificar(SolicitacaoCliente s) {
        if (!s.cep().matches("\\d{8}")) {
            throw new RegraVioladaException(HttpStatus.UNPROCESSABLE_ENTITY, "CEP deve ter 8 dígitos: " + s.cep());
        }
    }
}
