package br.com.alura.codechella;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

public interface VendaRepository extends ReactiveCrudRepository<Venda, Long> {
    Flux<Venda> findByIngressoId(Long ingressoId);
}
