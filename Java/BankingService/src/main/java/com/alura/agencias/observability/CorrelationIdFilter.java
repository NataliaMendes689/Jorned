package com.alura.agencias.observability;

import io.opentelemetry.api.trace.Span;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import org.jboss.logging.MDC;
import org.jboss.resteasy.reactive.server.ServerRequestFilter;
import org.jboss.resteasy.reactive.server.ServerResponseFilter;

import java.util.UUID;

@ApplicationScoped
public class CorrelationIdFilter {

    public static final String CORRELATION_ID_HEADER = "X-Correlation-Id";

    @ServerRequestFilter
    public void filterRequest(ContainerRequestContext requestContext) {
        String correlationId = requestContext.getHeaderString(CORRELATION_ID_HEADER);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }
        requestContext.setProperty(CORRELATION_ID_HEADER, correlationId);
        MDC.put("correlationId", correlationId);
        Span.current().setAttribute("correlation.id", correlationId);
    }

    @ServerResponseFilter
    public void filterResponse(
            ContainerRequestContext requestContext,
            ContainerResponseContext responseContext
    ) {
        Object prop = requestContext.getProperty(CORRELATION_ID_HEADER);
        String correlationId = prop != null ? prop.toString() : null;
        if (correlationId == null) {
            Object mdcValue = MDC.get("correlationId");
            if (mdcValue != null) {
                correlationId = mdcValue.toString();
            }
        }
        if (correlationId != null && !correlationId.isBlank()) {
            responseContext.getHeaders().putSingle(CORRELATION_ID_HEADER, correlationId);
        }
        MDC.remove("correlationId");
    }
}
