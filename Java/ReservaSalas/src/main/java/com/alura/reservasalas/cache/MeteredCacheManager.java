package com.alura.reservasalas.cache;

import io.micrometer.core.instrument.MeterRegistry;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

public class MeteredCacheManager implements CacheManager {

    private final CacheManager delegate;
    private final MeterRegistry meterRegistry;
    private final ConcurrentMap<String, MeteredCache> caches = new ConcurrentHashMap<>();

    public MeteredCacheManager(CacheManager delegate, MeterRegistry meterRegistry) {
        this.delegate = delegate;
        this.meterRegistry = meterRegistry;
    }

    @Override
    public Cache getCache(String name) {
        return caches.computeIfAbsent(name, n -> {
            Cache inner = delegate.getCache(n);
            return inner == null ? null : new MeteredCache(inner, meterRegistry);
        });
    }

    @Override
    public Collection<String> getCacheNames() {
        return delegate.getCacheNames();
    }

    public List<MeteredCache.CacheStats> coletarEstatisticas() {
        return getCacheNames().stream()
                .map(this::getCache)
                .filter(MeteredCache.class::isInstance)
                .map(MeteredCache.class::cast)
                .map(MeteredCache::stats)
                .toList();
    }
}
