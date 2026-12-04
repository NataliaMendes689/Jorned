package br.com.dio.padroes.cep;

import java.util.Optional;

/** Strategy: fonte concreta de endereços (fake offline ou ViaCEP), escolhida pelo perfil ativo. */
public interface ProvedorCep {

    /** @param cep apenas os 8 dígitos */
    Optional<DadosCep> buscar(String cep);
}
