package com.alura.reservasalas.observabilidade;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
public class TracingHelper {

    private final Tracer tracer;

    public TracingHelper(ObjectProvider<Tracer> tracerProvider) {
        this.tracer = tracerProvider.getIfAvailable();
    }

    public void enriquecerSpanReserva(Long salaId, String salaNome, String status) {
        if (tracer == null) {
            return;
        }
        Span span = tracer.currentSpan();
        if (span == null) {
            return;
        }
        if (salaId != null) {
            span.tag("reserva.sala_id", String.valueOf(salaId));
        }
        if (salaNome != null && !salaNome.isBlank()) {
            span.tag("reserva.sala", salaNome);
        }
        if (status != null && !status.isBlank()) {
            span.tag("reserva.status", status);
        }
    }

    public String traceIdAtual() {
        if (tracer == null || tracer.currentSpan() == null) {
            return "sem-trace";
        }
        return tracer.currentSpan().context().traceId();
    }

    public String spanIdAtual() {
        if (tracer == null || tracer.currentSpan() == null) {
            return "sem-span";
        }
        return tracer.currentSpan().context().spanId();
    }
}
