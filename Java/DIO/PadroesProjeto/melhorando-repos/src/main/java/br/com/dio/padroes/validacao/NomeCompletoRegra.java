package br.com.dio.padroes.validacao;

import org.springframework.http.HttpStatus;

import br.com.dio.padroes.erro.RegraVioladaException;

public class NomeCompletoRegra extends RegraCliente {

    @Override
    protected void verificar(SolicitacaoCliente s) {
        if (!s.nome().contains(" ")) {
            throw new RegraVioladaException(HttpStatus.UNPROCESSABLE_ENTITY, "Informe nome e sobrenome");
        }
    }
}
