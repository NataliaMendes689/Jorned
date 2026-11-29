package com.alura.agencias.service.messaging;

import br.com.alura.Agencia;
import com.alura.agencias.domain.messaging.AgenciaMessage;
import com.alura.agencias.repository.AgenciaRepository;
import com.alura.agencias.service.cache.RedisCacheService;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import io.quarkus.hibernate.reactive.panache.common.WithTransaction;
import io.quarkus.logging.Log;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.reactive.messaging.Incoming;

@ApplicationScoped
public class RemoverAgenciaService {

    private final AgenciaRepository agenciaRepository;
    private final RedisCacheService redisCacheService;
    private final Tracer tracer;

    public RemoverAgenciaService(
            AgenciaRepository agenciaRepository,
            RedisCacheService redisCacheService,
            Tracer tracer
    ) {
        this.agenciaRepository = agenciaRepository;
        this.redisCacheService = redisCacheService;
        this.tracer = tracer;
    }

    @WithTransaction
    @Incoming("remover-agencia-channel")
    public Uni<Void> consumirMensagem(Agencia mensagem) {
        Span span = tracer.spanBuilder("removerAgenciaKafkaAvro").startSpan();
        if (mensagem == null || mensagem.getCnpj() == null || mensagem.getCnpj().isBlank()) {
            try (Scope ignored = span.makeCurrent()) {
                span.addEvent("mensagem.invalida");
                Log.warn("Mensagem Avro invalida recebida para remocao de agencia");
            } finally {
                span.end();
            }
            return Uni.createFrom().voidItem();
        }

        AgenciaMessage agenciaMessage = new AgenciaMessage(
                mensagem.getNome(),
                mensagem.getRazaoSocial(),
                mensagem.getCnpj(),
                mensagem.getSituacaoCadastral()
        );
        span.setAttribute("agencia.cnpj", agenciaMessage.getCnpj());
        Log.infof("Processando remocao de agencia via Kafka/Avro: cnpj=%s", agenciaMessage.getCnpj());

        return agenciaRepository.findByCnpj(agenciaMessage.getCnpj())
                .onItem().transformToUni(agencia -> {
                    if (agencia == null) {
                        try (Scope ignored = span.makeCurrent()) {
                            span.addEvent("agencia.nao_encontrada");
                            Log.infof("Agencia cnpj=%s nao encontrada para remocao", agenciaMessage.getCnpj());
                        }
                        return Uni.createFrom().voidItem();
                    }
                    Long agenciaId = agencia.getId();
                    return agenciaRepository.deleteById(agenciaId)
                            .call(deletado -> Boolean.TRUE.equals(deletado) && agenciaId != null
                                    ? redisCacheService.del(RedisCacheService.agenciaKey(agenciaId))
                                            .onFailure().recoverWithNull()
                                    : Uni.createFrom().voidItem())
                            .invoke(deletado -> {
                                if (Boolean.TRUE.equals(deletado)) {
                                    try (Scope ignored = span.makeCurrent()) {
                                        span.addEvent("agencia.removida");
                                    }
                                }
                            })
                            .replaceWithVoid();
                })
                .onFailure().invoke(ex -> {
                    try (Scope ignored = span.makeCurrent()) {
                        String message = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
                        span.setStatus(StatusCode.ERROR, message);
                        span.recordException(ex);
                        Log.errorf(ex, "Erro ao remover agencia via Kafka CNPJ=%s", agenciaMessage.getCnpj());
                    }
                })
                .eventually((Runnable) span::end);
    }
}
