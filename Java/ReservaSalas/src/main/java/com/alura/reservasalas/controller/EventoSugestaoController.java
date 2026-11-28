package com.alura.reservasalas.controller;

import com.alura.reservasalas.domain.SugestaoAceitaRegistro;
import com.alura.reservasalas.dto.SugestaoAceitaEventRequest;
import com.alura.reservasalas.dto.SugestaoAceitaResponse;
import com.alura.reservasalas.event.EventoReserva;
import com.alura.reservasalas.event.EventoReservaPublisher;
import com.alura.reservasalas.observabilidade.ReservaMetricas;
import com.alura.reservasalas.observabilidade.TracingHelper;
import com.alura.reservasalas.repository.SugestaoAceitaRepository;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;

@RestController
@RequestMapping("/api/v1/eventos/sugestoes-aceitas")
public class EventoSugestaoController {

    private static final Logger log = LoggerFactory.getLogger(EventoSugestaoController.class);

    private final SugestaoAceitaRepository repository;
    private final ReservaMetricas metricas;
    private final TracingHelper tracingHelper;
    private final EventoReservaPublisher ssePublisher;
    private final Scheduler jdbcScheduler;

    public EventoSugestaoController(
            SugestaoAceitaRepository repository,
            ReservaMetricas metricas,
            TracingHelper tracingHelper,
            EventoReservaPublisher ssePublisher,
            @Qualifier("jdbcScheduler") Scheduler jdbcScheduler) {
        this.repository = repository;
        this.metricas = metricas;
        this.tracingHelper = tracingHelper;
        this.ssePublisher = ssePublisher;
        this.jdbcScheduler = jdbcScheduler;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<SugestaoAceitaResponse> registrar(@Valid @RequestBody SugestaoAceitaEventRequest request) {
        return Mono.fromCallable(() -> {
            String traceId = (request.traceId() != null && !request.traceId().isBlank())
                    ? request.traceId()
                    : tracingHelper.traceIdAtual();
            SugestaoAceitaRegistro salvo = repository.save(new SugestaoAceitaRegistro(
                    request.sugestaoId(),
                    request.salaId(),
                    request.salaNome(),
                    request.usuarioId(),
                    request.inicio(),
                    request.fim(),
                    request.pontuacao(),
                    request.motivo(),
                    request.reservaId(),
                    traceId,
                    request.aceitaEm()));

            tracingHelper.enriquecerSpanReserva(request.salaId(), request.salaNome(), "SUGESTAO_ACEITA");
            metricas.registrarSugestaoAceita(request.salaNome());
            ssePublisher.publicar(new EventoReserva(
                    UUID.randomUUID().toString(),
                    EventoReservaPublisher.TIPO_SUGESTAO_ACEITA,
                    request.reservaId(),
                    request.salaId(),
                    request.salaNome(),
                    request.usuarioId(),
                    request.inicio(),
                    request.fim(),
                    "SUGESTAO_ACEITA",
                    traceId,
                    Instant.now()));
            log.info("Evento SugestaoAceita registrado sugestaoId={} sala={} reservaId={}",
                    request.sugestaoId(), request.salaNome(), request.reservaId());
            return SugestaoAceitaResponse.from(salvo);
        }).subscribeOn(jdbcScheduler);
    }

    @GetMapping
    public Mono<List<SugestaoAceitaResponse>> listar() {
        return Mono.fromCallable(() -> repository.findAll().stream()
                        .map(SugestaoAceitaResponse::from)
                        .toList())
                .subscribeOn(jdbcScheduler);
    }
}
