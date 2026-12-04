package br.com.dio.padroes.cep;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

/** Proxy: mesma interface do provedor, mas guarda cada resposta para não repetir a consulta. */
@Component
public class CepComCache implements CepGateway {

    private final ProvedorCep provedor;
    private final Map<String, Optional<DadosCep>> cache = new ConcurrentHashMap<>();

    public CepComCache(ProvedorCep provedor) {
        this.provedor = provedor;
    }

    @Override
    public Optional<DadosCep> buscar(String cep) {
        return cache.computeIfAbsent(cep, provedor::buscar);
    }
}
