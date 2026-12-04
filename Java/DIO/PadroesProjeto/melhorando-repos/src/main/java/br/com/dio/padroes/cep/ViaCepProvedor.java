package br.com.dio.padroes.cep;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Adapter: converte a resposta do ViaCEP para {@link DadosCep}. Só ativo com o perfil {@code viacep}. */
@Component
@Profile("viacep")
public class ViaCepProvedor implements ProvedorCep {

    private final RestClient http;

    public ViaCepProvedor(RestClient.Builder builder, @Value("${cep.viacep.url}") String url) {
        this.http = builder.baseUrl(url).build();
    }

    @Override
    public Optional<DadosCep> buscar(String cep) {
        RespostaViaCep resposta = http.get().uri("/{cep}/json/", cep).retrieve().body(RespostaViaCep.class);
        return Optional.ofNullable(resposta)
                .filter(r -> !Boolean.TRUE.equals(r.erro()))
                .map(r -> new DadosCep(cep, r.logradouro(), r.bairro(), r.localidade(), r.uf()));
    }

    /** Formato do JSON do ViaCEP; {@code erro} vem como {@code true} quando o CEP não existe. */
    record RespostaViaCep(String logradouro, String bairro, String localidade, String uf, Boolean erro) {
    }
}
