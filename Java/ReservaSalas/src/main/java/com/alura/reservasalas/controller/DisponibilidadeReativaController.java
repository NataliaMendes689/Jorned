package com.alura.reservasalas.controller;

import com.alura.reservasalas.dto.DisponibilidadeSalaResponse;
import com.alura.reservasalas.dto.PaginaDisponibilidadeResponse;
import com.alura.reservasalas.service.DisponibilidadeService;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;

@RestController
@RequestMapping("/api/v1/reativo/disponibilidade")
public class DisponibilidadeReativaController {

    private final DisponibilidadeService disponibilidadeService;
    private final Scheduler jdbcScheduler;

    public DisponibilidadeReativaController(
            DisponibilidadeService disponibilidadeService,
            @Qualifier("jdbcScheduler") Scheduler jdbcScheduler) {
        this.disponibilidadeService = disponibilidadeService;
        this.jdbcScheduler = jdbcScheduler;
    }

    @GetMapping
    public Mono<PaginaDisponibilidadeResponse> consultar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fim,
            @RequestParam(required = false) Long salaId,
            @RequestParam(required = false) Integer capacidadeMinima,
            @RequestParam(required = false) String localizacao,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Mono.fromCallable(() -> disponibilidadeService.consultarDisponibilidade(
                        inicio, fim, salaId, capacidadeMinima, localizacao, page, size))
                .subscribeOn(jdbcScheduler);
    }

    @GetMapping(value = "/stream", produces = MediaType.APPLICATION_NDJSON_VALUE)
    public Flux<DisponibilidadeSalaResponse> streamDisponibilidade(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fim,
            @RequestParam(required = false) Long salaId,
            @RequestParam(required = false) Integer capacidadeMinima,
            @RequestParam(required = false) String localizacao,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return consultar(inicio, fim, salaId, capacidadeMinima, localizacao, page, size)
                .flatMapMany(pagina -> Flux.fromIterable(pagina.conteudo()))
                .limitRate(Math.max(1, size));
    }
}
