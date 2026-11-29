package br.com.alura.service;

import br.com.alura.domain.Agencia;
import br.com.alura.messaging.InativarAgenciaProducer;
import br.com.alura.repository.SituacaoCadastralRepository;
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

    public SituacaoCadastralService(
            SituacaoCadastralRepository situacaoCadastralRepository,
            InativarAgenciaProducer producer
    ) {
        this.situacaoCadastralRepository = situacaoCadastralRepository;
        this.producer = producer;
    }

    @WithTransaction
    public Uni<Void> cadastrar(Agencia agencia) {
        return situacaoCadastralRepository.persist(agencia).replaceWithVoid();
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
        return situacaoCadastralRepository.findByCnpj(cnpj);
    }

    @WithTransaction
    public Uni<Integer> alterar(Agencia agencia) {
        return situacaoCadastralRepository
                .update("situacaoCadastral = ?1 where cnpj = ?2",
                        agencia.getSituacaoCadastral(), agencia.getCnpj())
                .call(atualizadas -> (atualizadas != null && atualizadas > 0)
                        ? producer.enviarMensagemSmallRyeMutinyEmitter(agencia)
                        : Uni.createFrom().voidItem())
                .invoke(atualizadas -> Log.infof("Situacao cadastral CNPJ=%s atualizada (%d registros)", agencia.getCnpj(), atualizadas));
    }
}
