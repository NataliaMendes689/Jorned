package com.alura.reservasalas.controller;

import com.alura.reservasalas.batch.ManutencaoDiariaService;
import com.alura.reservasalas.dto.ConsolidacaoDiariaResponse;
import com.alura.reservasalas.dto.ExecucaoBatchResponse;
import com.alura.reservasalas.dto.LembreteReservaResponse;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;

@RestController
@RequestMapping("/api/v1/batch")
public class BatchController {

    private final ManutencaoDiariaService manutencaoDiariaService;
    private final Scheduler jdbcScheduler;

    public BatchController(
            ManutencaoDiariaService manutencaoDiariaService,
            @Qualifier("jdbcScheduler") Scheduler jdbcScheduler) {
        this.manutencaoDiariaService = manutencaoDiariaService;
        this.jdbcScheduler = jdbcScheduler;
    }

    @PostMapping("/manutencao-diaria")
    public Mono<ExecucaoBatchResponse> executarManutencaoDiaria(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dataReferencia,
            @RequestParam(defaultValue = "false") boolean reprocessar) {
        return Mono.fromCallable(() -> manutencaoDiariaService.executar(dataReferencia, reprocessar))
                .subscribeOn(jdbcScheduler);
    }

    @GetMapping("/consolidacoes")
    public Mono<List<ConsolidacaoDiariaResponse>> listarConsolidacoes() {
        return Mono.fromCallable(manutencaoDiariaService::listarConsolidacoes)
                .subscribeOn(jdbcScheduler);
    }

    @GetMapping("/lembretes")
    public Mono<List<LembreteReservaResponse>> listarLembretes() {
        return Mono.fromCallable(manutencaoDiariaService::listarLembretes)
                .subscribeOn(jdbcScheduler);
    }
}
