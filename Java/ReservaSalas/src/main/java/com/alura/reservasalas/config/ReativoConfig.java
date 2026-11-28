package com.alura.reservasalas.config;

import com.alura.reservasalas.observabilidade.CorrelationWebFilter;
import io.micrometer.context.ContextRegistry;
import jakarta.annotation.PostConstruct;
import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Hooks;
import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;

@Configuration
public class ReativoConfig {

    @PostConstruct
    public void configurarContextPropagation() {
        Hooks.enableAutomaticContextPropagation();
        registrarMdcAccessor(CorrelationWebFilter.MDC_CORRELATION_ID);
        registrarMdcAccessor(CorrelationWebFilter.MDC_TRACE_ID);
        registrarMdcAccessor(CorrelationWebFilter.MDC_SPAN_ID);
    }

    @Bean(name = "jdbcScheduler", destroyMethod = "dispose")
    public Scheduler jdbcScheduler() {
        return Schedulers.newBoundedElastic(32, 200, "jpa-blocking");
    }

    private static void registrarMdcAccessor(String key) {
        ContextRegistry.getInstance().registerThreadLocalAccessor(
                key,
                () -> MDC.get(key),
                valor -> MDC.put(key, valor),
                () -> MDC.remove(key));
    }
}
