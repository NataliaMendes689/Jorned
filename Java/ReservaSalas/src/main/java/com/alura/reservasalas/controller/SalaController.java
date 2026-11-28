package com.alura.reservasalas.controller;

import com.alura.reservasalas.dto.SalaRequest;
import com.alura.reservasalas.dto.SalaResponse;
import com.alura.reservasalas.service.SalaService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/v1/salas")
public class SalaController {

    private final SalaService salaService;
    private final Scheduler jdbcScheduler;

    public SalaController(
            SalaService salaService,
            @Qualifier("jdbcScheduler") Scheduler jdbcScheduler) {
        this.salaService = salaService;
        this.jdbcScheduler = jdbcScheduler;
    }

    @GetMapping
    public Mono<Page<SalaResponse>> listar(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Mono.fromCallable(() -> salaService.listar(PageRequest.of(page, size)))
                .subscribeOn(jdbcScheduler);
    }

    @GetMapping("/{id}")
    public Mono<SalaResponse> buscar(@PathVariable Long id) {
        return Mono.fromCallable(() -> salaService.buscar(id))
                .subscribeOn(jdbcScheduler);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<SalaResponse> criar(@Valid @RequestBody SalaRequest request) {
        return Mono.fromCallable(() -> salaService.criar(request))
                .subscribeOn(jdbcScheduler);
    }

    @PutMapping("/{id}")
    public Mono<SalaResponse> atualizar(@PathVariable Long id, @Valid @RequestBody SalaRequest request) {
        return Mono.fromCallable(() -> salaService.atualizar(id, request))
                .subscribeOn(jdbcScheduler);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> remover(@PathVariable Long id) {
        return Mono.fromRunnable(() -> salaService.remover(id))
                .subscribeOn(jdbcScheduler)
                .then();
    }
}
