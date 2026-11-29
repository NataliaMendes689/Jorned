package br.com.alura.service;

import br.com.alura.domain.Audit;
import br.com.alura.repository.BankingAuditRepository;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.hibernate.reactive.panache.common.WithSession;
import io.quarkus.hibernate.reactive.panache.common.WithTransaction;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.LocalDateTime;
import java.util.List;

@ApplicationScoped
public class BankingAuditService {

    private final BankingAuditRepository repository;
    private final MeterRegistry meterRegistry;

    public BankingAuditService(BankingAuditRepository repository, MeterRegistry meterRegistry) {
        this.repository = repository;
        this.meterRegistry = meterRegistry;
    }

    @WithTransaction
    public Uni<Audit> cadastrar(Audit audit) {
        if (audit.getDateTime() == null) {
            audit.setDateTime(LocalDateTime.now());
        }
        return repository.persist(audit)
                .invoke(() -> meterRegistry.counter("audit_registrada_count").increment());
    }

    @WithSession
    public Uni<List<Audit>> listarTodos() {
        return repository.listAll();
    }

    @WithSession
    public Uni<List<Audit>> buscarPorCnpj(String cnpj) {
        return repository.listByCnpj(cnpj);
    }

    public Multi<Audit> listarComoStream() {
        return repository.listAll()
                .onItem().transformToMulti(Multi.createFrom()::iterable);
    }
}
