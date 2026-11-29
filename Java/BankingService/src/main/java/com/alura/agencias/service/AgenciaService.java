package com.alura.agencias.service;

import com.alura.agencias.domain.Agencia;
import com.alura.agencias.domain.http.AgenciaHttp;
import com.alura.agencias.domain.http.SituacaoCadastral;
import com.alura.agencias.exception.AgenciaNaoAtivaOuNaoEncontradaException;
import com.alura.agencias.repository.AgenciaRepository;
import com.alura.agencias.service.http.SituacaoCadastralHttpService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.hibernate.reactive.panache.common.WithSession;
import io.quarkus.hibernate.reactive.panache.common.WithTransaction;
import io.quarkus.logging.Log;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.util.List;

@ApplicationScoped
public class AgenciaService {

    private final AgenciaRepository agenciaRepository;
    private final MeterRegistry meterRegistry;

    @RestClient
    SituacaoCadastralHttpService situacaoCadastralHttpService;

    AgenciaService(AgenciaRepository agenciaRepository, MeterRegistry meterRegistry) {
        this.agenciaRepository = agenciaRepository;
        this.meterRegistry = meterRegistry;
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

    @WithSession
    public Uni<Agencia> buscarPorId(Long id) {
        return agenciaRepository.findById(id);
    }

    @WithTransaction
    public Uni<Boolean> deletar(Long id) {
        return agenciaRepository.deleteById(id)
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
                .invoke(atualizadas -> Log.infof("Agencia CNPJ=%s atualizada (%d registros)", agencia.getCnpj(), atualizadas));
    }
}
