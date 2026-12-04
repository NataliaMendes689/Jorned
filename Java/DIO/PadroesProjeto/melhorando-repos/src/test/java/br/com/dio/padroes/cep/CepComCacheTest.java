package br.com.dio.padroes.cep;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

class CepComCacheTest {

    @Test
    void consultaOProvedorUmaVezPorCep() {
        AtomicInteger chamadas = new AtomicInteger();
        CepComCache proxy = new CepComCache(cep -> {
            chamadas.incrementAndGet();
            return Optional.empty();
        });
        proxy.buscar("01001000");
        proxy.buscar("01001000");
        proxy.buscar("14801788");
        assertThat(chamadas).hasValue(2);
    }
}
