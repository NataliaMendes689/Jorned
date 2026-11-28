package com.alura.reservasalas.controller;

import com.alura.reservasalas.dto.ReservaRequest;
import com.alura.reservasalas.dto.ReservaResponse;
import com.alura.reservasalas.service.ReservaService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;

@RestController
@RequestMapping("/api/v1/reservas")
public class ReservaController {

    private final ReservaService reservaService;
    private final Scheduler jdbcScheduler;

    public ReservaController(
            ReservaService reservaService,
            @Qualifier("jdbcScheduler") Scheduler jdbcScheduler) {
        this.reservaService = reservaService;
        this.jdbcScheduler = jdbcScheduler;
    }

    @GetMapping
    public Mono<Page<ReservaResponse>> listar(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Mono.fromCallable(() -> reservaService.listar(PageRequest.of(page, size)))
                .subscribeOn(jdbcScheduler);
    }

    @GetMapping("/{id}")
    public Mono<ReservaResponse> buscar(@PathVariable Long id) {
        return Mono.fromCallable(() -> reservaService.buscar(id))
                .subscribeOn(jdbcScheduler);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<ReservaResponse> criar(@Valid @RequestBody ReservaRequest request) {
        return Mono.fromCallable(() -> reservaService.criar(request))
                .subscribeOn(jdbcScheduler);
    }

    @PutMapping("/{id}")
    public Mono<ReservaResponse> atualizar(@PathVariable Long id, @Valid @RequestBody ReservaRequest request) {
        return Mono.fromCallable(() -> reservaService.atualizar(id, request))
                .subscribeOn(jdbcScheduler);
    }

    @PostMapping("/{id}/cancelamento")
    public Mono<ReservaResponse> cancelar(@PathVariable Long id) {
        return Mono.fromCallable(() -> reservaService.cancelar(id))
                .subscribeOn(jdbcScheduler);
    }
}
