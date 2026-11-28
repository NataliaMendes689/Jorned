package com.alura.reservasalas.cache;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.cache.Cache;

public class MeteredCache implements Cache {

    private final Cache delegate;
    private final Counter hitCounter;
    private final Counter missCounter;
    private final Counter evictionCounter;
    private final AtomicLong hits = new AtomicLong();
    private final AtomicLong misses = new AtomicLong();
    private final AtomicLong evictions = new AtomicLong();

    public MeteredCache(Cache delegate, MeterRegistry meterRegistry) {
        this.delegate = delegate;
        String name = delegate.getName();
        this.hitCounter = Counter.builder("reserva_salas_cache_gets_total")
                .description("Total de leituras de cache por resultado (hit/miss)")
                .tag("cache", name)
                .tag("result", "hit")
                .register(meterRegistry);
        this.missCounter = Counter.builder("reserva_salas_cache_gets_total")
                .description("Total de leituras de cache por resultado (hit/miss)")
                .tag("cache", name)
                .tag("result", "miss")
                .register(meterRegistry);
        this.evictionCounter = Counter.builder("reserva_salas_cache_evictions_total")
                .description("Total de invalidações de cache")
                .tag("cache", name)
                .register(meterRegistry);
    }

    @Override
    public String getName() {
        return delegate.getName();
    }

    @Override
    public Object getNativeCache() {
        return delegate.getNativeCache();
    }

    @Override
    public ValueWrapper get(Object key) {
        ValueWrapper wrapper = delegate.get(key);
        registrarResultado(wrapper != null);
        return wrapper;
    }

    @Override
    public <T> T get(Object key, Class<T> type) {
        T value = delegate.get(key, type);
        registrarResultado(value != null);
        return value;
    }

    @Override
    public <T> T get(Object key, Callable<T> valueLoader) {
        ValueWrapper existing = delegate.get(key);
        if (existing != null) {
            registrarResultado(true);
            @SuppressWarnings("unchecked")
            T cached = (T) existing.get();
            return cached;
        }
        registrarResultado(false);
        return delegate.get(key, valueLoader);
    }

    @Override
    public void put(Object key, Object value) {
        delegate.put(key, value);
    }

    @Override
    public ValueWrapper putIfAbsent(Object key, Object value) {
        return delegate.putIfAbsent(key, value);
    }

    @Override
    public void evict(Object key) {
        delegate.evict(key);
        evictions.incrementAndGet();
        evictionCounter.increment();
    }

    @Override
    public void clear() {
        delegate.clear();
        evictions.incrementAndGet();
        evictionCounter.increment();
    }

    public CacheStats stats() {
        long h = hits.get();
        long m = misses.get();
        long total = h + m;
        double rate = total == 0 ? 0.0 : (double) h / total;
        return new CacheStats(getName(), h, m, evictions.get(), rate);
    }

    private void registrarResultado(boolean hit) {
        if (hit) {
            hits.incrementAndGet();
            hitCounter.increment();
        } else {
            misses.incrementAndGet();
            missCounter.increment();
        }
    }

    public record CacheStats(String cache, long hits, long misses, long evictions, double hitRate) {
    }
}
