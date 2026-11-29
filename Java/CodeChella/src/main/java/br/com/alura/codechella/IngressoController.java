package br.com.alura.codechella;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;

import java.time.Duration;

@RestController
@RequestMapping("/ingressos")
public class IngressoController {

    private final IngressoService servico;
    private final Sinks.Many<IngressoDto> ingressoSink;
    private final Duration sseDelay;

    public IngressoController(
            IngressoService servico,
            @Value("${codechella.sse.delay:4s}") Duration sseDelay) {
        this.servico = servico;
        this.sseDelay = sseDelay;
        this.ingressoSink = Sinks.many().multicast().onBackpressureBuffer();
    }

    @GetMapping
    public Flux<IngressoDto> obterTodos() {
        return servico.obterTodos();
    }

    @GetMapping("/evento/{eventoId}")
    public Flux<IngressoDto> obterPorEventoId(@PathVariable Long eventoId) {
        return servico.obterPorEventoId(eventoId);
    }

    @GetMapping(value = "/{id}/disponivel", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<IngressoDto> totalDisponivel(@PathVariable Long id) {
        return Flux.merge(
                        servico.obterPorId(id),
                        ingressoSink.asFlux()
                                .filter(i -> i.id() != null && i.id().equals(id)))
                .delayElements(sseDelay);
    }

    @GetMapping("/{id}")
    public Mono<IngressoDto> obterPorId(@PathVariable Long id) {
        return servico.obterPorId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<IngressoDto> cadastrar(@Valid @RequestBody IngressoDto dto) {
        return servico.cadastrar(dto);
    }

    @PostMapping("/compra")
    public Mono<IngressoDto> comprar(@Valid @RequestBody CompraDto dto) {
        return servico.comprar(dto)
                .doOnSuccess(i -> {
                    if (i != null) {
                        ingressoSink.tryEmitNext(i);
                    }
                });
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> excluir(@PathVariable Long id) {
        return servico.excluir(id);
    }

    @PutMapping("/{id}")
    public Mono<IngressoDto> alterar(@PathVariable Long id, @Valid @RequestBody IngressoDto dto) {
        return servico.alterar(id, dto);
    }
}
