package br.com.alura.repository;

import br.com.alura.domain.Audit;
import io.quarkus.hibernate.reactive.panache.PanacheRepository;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;

@ApplicationScoped
public class BankingAuditRepository implements PanacheRepository<Audit> {

    public Uni<List<Audit>> listByCnpj(String cnpj) {
        return list("cnpj", cnpj);
    }
}
