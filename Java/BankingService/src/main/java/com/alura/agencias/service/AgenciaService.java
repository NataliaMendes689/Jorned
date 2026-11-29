package com.alura.agencias.service;

import com.alura.agencias.domain.Agencia;
import com.alura.agencias.domain.http.AgenciaHttp;
import com.alura.agencias.domain.http.SituacaoCadastral;
import com.alura.agencias.exception.AgenciaNaoAtivaOuNaoEncontradaException;
import com.alura.agencias.repository.AgenciaRepository;
import com.alura.agencias.service.cache.RedisCacheService;
import com.alura.agencias.service.http.SituacaoCadastralHttpService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.hibernate.reactive.panache.common.WithSession;
import io.quarkus.hibernate.reactive.panache.common.WithTransaction;
import io.quarkus.logging.Log;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.util.List;

@ApplicationScoped
public class AgenciaService {

    private static final String CACHE_PREFIX = "agencia_";
    private static final int CACHE_TTL_SECONDS = 3600;

    private final AgenciaRepository agenciaRepository;
    private final MeterRegistry meterRegistry;
    private final RedisCacheService redisCacheService;
    private final ObjectMapper objectMapper;

    @RestClient
    SituacaoCadastralHttpService situacaoCadastralHttpService;

    AgenciaService(
            AgenciaRepository agenciaRepository,
            MeterRegistry meterRegistry,
            RedisCacheService redisCacheService,
            ObjectMapper objectMapper
    ) {
        this.agenciaRepository = agenciaRepository;
        this.meterRegistry = meterRegistry;
        this.redisCacheService = redisCacheService;
        this.objectMapper = objectMapper;
    }

    @WithTransaction
    public Uni<Void> cadastrar(Agencia agencia) {
        Counter naoAdicionadaCounter = this.meterRegistry.counter("agencia_nao_adicionada_count");
        return situacaoCadastralHttpService.buscarPorCnpj(agencia.getCnpj())
                .onItem()
                .ifNull().failWith(() -> {
                    naoAdicionadaCounter.increment();
                    return new AgenciaNaoAtivaOuNaoEncontradaException();
                })
                .invoke(a -> Log.infof("Agencia com CNPJ %s encontrada na consulta cadastral", a.getCnpj()))
                .onItem().transformToUni(agenciaHttp -> persistirSeAtiva(agenciaHttp, agencia, naoAdicionadaCounter));
    }

    private Uni<Void> persistirSeAtiva(AgenciaHttp agenciaHttp, Agencia agencia, Counter naoAdicionadaCounter) {
        if (SituacaoCadastral.ATIVO.equals(agenciaHttp.getSituacaoCadastral())) {
            return agenciaRepository.persist(agencia)
                    .invoke(() -> {
                        this.meterRegistry.counter("agencia_adicionada_count").increment();
                        Log.infof("Agencia com CNPJ %s foi adicionada", agencia.getCnpj());
                    })
                    .replaceWithVoid();
        }
        Log.warnf("Agencia com CNPJ %s nao esta ativa (status=%s)", agencia.getCnpj(), agenciaHttp.getSituacaoCadastral());
        naoAdicionadaCounter.increment();
        return Uni.createFrom().failure(new AgenciaNaoAtivaOuNaoEncontradaException());
    }

    @WithSession
    public Uni<List<Agencia>> listarTodas() {
        return agenciaRepository.listAll();
    }

    public Multi<Agencia> listarComoStream() {
        return agenciaRepository.listAll()
                .onItem().transformToMulti(Multi.createFrom()::iterable);
    }

    @WithSession
    public Uni<Agencia> buscarPorId(Long id) {
        String key = CACHE_PREFIX + id;
        return buscarNoCache(key)
                .onItem().ifNull().switchTo(() -> buscarNoBanco(key, id));
    }

    private Uni<Agencia> buscarNoCache(String key) {
        this.meterRegistry.counter("agencia_busca_cache_count").increment();
        return redisCacheService.get(key)
                .onFailure().recoverWithNull()
                .onItem().ifNotNull().transform(json -> {
                    try {
                        Agencia agencia = objectMapper.readValue(json, Agencia.class);
                        this.meterRegistry.counter("agencia_cache_hit_count").increment();
                        Log.infof("Agencia encontrada no cache Redis (key=%s)", key);
                        return agencia;
                    } catch (Exception e) {
                        Log.warnf(e, "Falha ao desserializar cache da key=%s", key);
                        return null;
                    }
                });
    }

    private Uni<Agencia> buscarNoBanco(String key, Long id) {
        return agenciaRepository.findById(id)
                .onItem().ifNotNull().call(agencia -> salvarNoCache(key, agencia));
    }

    private Uni<Void> salvarNoCache(String key, Agencia agencia) {
        try {
            String json = objectMapper.writeValueAsString(agencia);
            return redisCacheService.set(key, json, CACHE_TTL_SECONDS)
                    .onFailure().recoverWithNull();
        } catch (Exception e) {
            Log.warnf(e, "Falha ao serializar agencia para cache (key=%s)", key);
            return Uni.createFrom().voidItem();
        }
    }

    private Uni<Void> invalidarCache(Long id) {
        if (id == null) {
            return Uni.createFrom().voidItem();
        }
        return redisCacheService.del(CACHE_PREFIX + id)
                .onFailure().recoverWithNull();
    }

    @WithTransaction
    public Uni<Boolean> deletar(Long id) {
        return agenciaRepository.deleteById(id)
                .call(deletado -> Boolean.TRUE.equals(deletado)
                        ? invalidarCache(id)
                        : Uni.createFrom().voidItem())
                .invoke(deletado -> {
                    if (Boolean.TRUE.equals(deletado)) {
                        Log.infof("Agencia id=%d deletada", id);
                    }
                });
    }

    @WithTransaction
    public Uni<Integer> alterar(Agencia agencia) {
        return agenciaRepository
                .update("nome = ?1, razaoSocial = ?2, cnpj = ?3 where id = ?4",
                        agencia.getNome(),
                        agencia.getRazaoSocial(),
                        agencia.getCnpj(),
                        agencia.getId()
                )
                .call(atualizadas -> (atualizadas != null && atualizadas > 0)
                        ? invalidarCache(agencia.getId())
                        : Uni.createFrom().voidItem())
                .invoke(atualizadas -> Log.infof("Agencia CNPJ=%s atualizada (%d registros)", agencia.getCnpj(), atualizadas));
    }
}
