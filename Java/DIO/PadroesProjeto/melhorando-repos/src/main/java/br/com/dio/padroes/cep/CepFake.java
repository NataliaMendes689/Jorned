package br.com.dio.padroes.cep;

import java.util.Map;
import java.util.Optional;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Provedor offline com CEPs fictícios; ativo em todo perfil que não seja {@code viacep}. */
@Component
@Profile("!viacep")
public class CepFake implements ProvedorCep {

    private static final Map<String, DadosCep> ENDERECOS = Map.of(
            "01001000", new DadosCep("01001000", "Praça das Acácias", "Centro", "São Paulo", "SP"),
            "14801788", new DadosCep("14801788", "Rua dos Ipês", "Jardim Primavera", "Araraquara", "SP"),
            "30140071", new DadosCep("30140071", "Avenida das Palmeiras", "Funcionários", "Belo Horizonte", "MG"));

    @Override
    public Optional<DadosCep> buscar(String cep) {
        return Optional.ofNullable(ENDERECOS.get(cep));
    }
}
