package br.com.alura.service;

import br.com.alura.domain.Agencia;
import br.com.alura.messaging.InativarAgenciaProducer;
import br.com.alura.repository.SituacaoCadastralRepository;
import io.micrometer.core.instrument.MeterRegistry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import io.quarkus.hibernate.reactive.panache.common.WithSession;
import io.quarkus.hibernate.reactive.panache.common.WithTransaction;
import io.quarkus.logging.Log;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;

@ApplicationScoped
public class SituacaoCadastralService {

    private final SituacaoCadastralRepository situacaoCadastralRepository;
    private final InativarAgenciaProducer producer;
    private final MeterRegistry meterRegistry;
    private final Tracer tracer;

    public SituacaoCadastralService(
            SituacaoCadastralRepository situacaoCadastralRepository,
            InativarAgenciaProducer producer,
            MeterRegistry meterRegistry,
            Tracer tracer
    ) {
        this.situacaoCadastralRepository = situacaoCadastralRepository;
        this.producer = producer;
        this.meterRegistry = meterRegistry;
        this.tracer = tracer;
    }

    @WithTransaction
    public Uni<Void> cadastrar(Agencia agencia) {
        Log.debugf("Cadastrando situacao cadastral CNPJ=%s", agencia.getCnpj());
        return situacaoCadastralRepository.persist(agencia)
                .invoke(() -> {
                    meterRegistry.counter("situacao_cadastral_cadastrada_count").increment();
                    Log.infof("Situacao cadastral cadastrada para CNPJ=%s", agencia.getCnpj());
                })
                .replaceWithVoid();
    }

    @WithSession
    public Uni<List<Agencia>> buscarTodos() {
        return situacaoCadastralRepository.findAll().list();
    }

    public Multi<Agencia> buscarTodosStream() {
        return situacaoCadastralRepository.findAll().list()
                .onItem().transformToMulti(Multi.createFrom()::iterable);
    }

    @WithSession
    public Uni<Agencia> buscarPorCnpj(String cnpj) {
        Log.debugf("Consultando situacao cadastral CNPJ=%s", cnpj);
        return situacaoCadastralRepository.findByCnpj(cnpj);
    }

    @WithTransaction
    public Uni<Integer> alterar(Agencia agencia) {
        Span span = tracer.spanBuilder("alterarSituacaoCadastral")
                .setAttribute("agencia.cnpj", agencia.getCnpj())
                .setAttribute("agencia.situacao_cadastral", agencia.getSituacaoCadastral())
                .startSpan();

        return situacaoCadastralRepository
                .update("situacaoCadastral = ?1 where cnpj = ?2",
                        agencia.getSituacaoCadastral(), agencia.getCnpj())
                .call(atualizadas -> (atualizadas != null && atualizadas > 0)
                        ? producer.enviarMensagemSmallRyeMutinyEmitter(agencia)
                        : Uni.createFrom().voidItem())
                .invoke(atualizadas -> {
                    try (Scope ignored = span.makeCurrent()) {
                        registrarMetricasETraceAlteracao(agencia, atualizadas, span);
                    }
                })
                .onFailure().invoke(ex -> {
                    try (Scope ignored = span.makeCurrent()) {
                        String message = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
                        span.setStatus(StatusCode.ERROR, message);
                        span.recordException(ex);
                        Log.errorf(ex, "Erro ao alterar situacao cadastral CNPJ=%s", agencia.getCnpj());
                    }
                })
                .eventually((Runnable) span::end);
    }

    private void registrarMetricasETraceAlteracao(Agencia agencia, Integer atualizadas, Span span) {
        int registros = atualizadas != null ? atualizadas : 0;
        span.setAttribute("agencia.registros_atualizados", registros);
        if (registros == 0) {
            meterRegistry.counter("situacao_cadastral_nao_encontrada_count").increment();
            span.addEvent("situacao_cadastral.nao_encontrada");
            Log.warnf("Agencia CNPJ=%s nao encontrada para alteracao de situacao", agencia.getCnpj());
            return;
        }
        meterRegistry.counter("situacao_cadastral_alterada_count").increment();
        if ("INATIVO".equalsIgnoreCase(agencia.getSituacaoCadastral())) {
            meterRegistry.counter("situacao_cadastral_inativada_count").increment();
        }
        span.addEvent("situacao_cadastral.atualizada");
        Log.infof("Situacao cadastral CNPJ=%s atualizada (%d registros)", agencia.getCnpj(), registros);
    }
}
