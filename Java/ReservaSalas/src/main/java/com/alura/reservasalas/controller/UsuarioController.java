package com.alura.reservasalas.controller;

import com.alura.reservasalas.dto.UsuarioRequest;
import com.alura.reservasalas.dto.UsuarioResponse;
import com.alura.reservasalas.service.UsuarioService;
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
@RequestMapping("/api/v1/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final Scheduler jdbcScheduler;

    public UsuarioController(
            UsuarioService usuarioService,
            @Qualifier("jdbcScheduler") Scheduler jdbcScheduler) {
        this.usuarioService = usuarioService;
        this.jdbcScheduler = jdbcScheduler;
    }

    @GetMapping
    public Mono<Page<UsuarioResponse>> listar(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Mono.fromCallable(() -> usuarioService.listar(PageRequest.of(page, size)))
                .subscribeOn(jdbcScheduler);
    }

    @GetMapping("/{id}")
    public Mono<UsuarioResponse> buscar(@PathVariable Long id) {
        return Mono.fromCallable(() -> usuarioService.buscar(id))
                .subscribeOn(jdbcScheduler);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<UsuarioResponse> criar(@Valid @RequestBody UsuarioRequest request) {
        return Mono.fromCallable(() -> usuarioService.criar(request))
                .subscribeOn(jdbcScheduler);
    }

    @PutMapping("/{id}")
    public Mono<UsuarioResponse> atualizar(@PathVariable Long id, @Valid @RequestBody UsuarioRequest request) {
        return Mono.fromCallable(() -> usuarioService.atualizar(id, request))
                .subscribeOn(jdbcScheduler);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> remover(@PathVariable Long id) {
        return Mono.fromRunnable(() -> usuarioService.remover(id))
                .subscribeOn(jdbcScheduler)
                .then();
    }
}
