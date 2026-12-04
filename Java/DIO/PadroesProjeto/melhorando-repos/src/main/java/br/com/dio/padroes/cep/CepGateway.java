package br.com.dio.padroes.cep;

import java.util.Optional;

/** Porta de consulta de CEP usada pela fachada de clientes. */
public interface CepGateway {

    Optional<DadosCep> buscar(String cep);
}
