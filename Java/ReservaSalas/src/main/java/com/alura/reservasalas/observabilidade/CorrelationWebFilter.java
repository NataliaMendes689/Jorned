package com.alura.reservasalas.observabilidade;

import io.micrometer.tracing.Tracer;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class CorrelationWebFilter implements WebFilter {

    public static final String HEADER_CORRELATION_ID = "X-Correlation-Id";
    public static final String MDC_CORRELATION_ID = "correlationId";
    public static final String MDC_TRACE_ID = "traceId";
    public static final String MDC_SPAN_ID = "spanId";

    private final Tracer tracer;

    public CorrelationWebFilter(ObjectProvider<Tracer> tracerProvider) {
        this.tracer = tracerProvider.getIfAvailable();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String headerValue = exchange.getRequest().getHeaders().getFirst(HEADER_CORRELATION_ID);
        String correlationId = (headerValue == null || headerValue.isBlank())
                ? UUID.randomUUID().toString()
                : headerValue.trim();

        exchange.getResponse().getHeaders().set(HEADER_CORRELATION_ID, correlationId);

        String traceId = (tracer != null && tracer.currentSpan() != null)
                ? tracer.currentSpan().context().traceId()
                : "sem-trace";
        String spanId = (tracer != null && tracer.currentSpan() != null)
                ? tracer.currentSpan().context().spanId()
                : "sem-span";

        MDC.put(MDC_CORRELATION_ID, correlationId);
        MDC.put(MDC_TRACE_ID, traceId);
        MDC.put(MDC_SPAN_ID, spanId);

        return chain.filter(exchange)
                .contextWrite(ctx -> ctx
                        .put(MDC_CORRELATION_ID, correlationId)
                        .put(MDC_TRACE_ID, traceId)
                        .put(MDC_SPAN_ID, spanId))
                .doFinally(signal -> {
                    MDC.remove(MDC_CORRELATION_ID);
                    MDC.remove(MDC_TRACE_ID);
                    MDC.remove(MDC_SPAN_ID);
                });
    }
}
