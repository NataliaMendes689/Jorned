package com.alura.reservasalas.controller;

import com.alura.reservasalas.cache.MeteredCache;
import com.alura.reservasalas.cache.MeteredCacheManager;
import java.util.List;
import org.springframework.cache.CacheManager;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/observabilidade")
public class ObservabilidadeController {

    private final CacheManager cacheManager;

    public ObservabilidadeController(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    @GetMapping("/cache")
    public Mono<List<MeteredCache.CacheStats>> estatisticasCache() {
        if (cacheManager instanceof MeteredCacheManager metered) {
            return Mono.just(metered.coletarEstatisticas());
        }
        return Mono.just(List.of());
    }
}
