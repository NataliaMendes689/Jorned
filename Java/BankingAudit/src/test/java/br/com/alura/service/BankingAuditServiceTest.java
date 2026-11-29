package br.com.alura.service;

import br.com.alura.domain.Audit;
import br.com.alura.repository.BankingAuditRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.helpers.test.AssertSubscriber;
import io.smallrye.mutiny.helpers.test.UniAssertSubscriber;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ExtendWith(MockitoExtension.class)
class BankingAuditServiceTest {

    @Mock
    BankingAuditRepository repository;

    private SimpleMeterRegistry meterRegistry;
    private BankingAuditService service;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        service = new BankingAuditService(repository, meterRegistry);
    }

    @Test
    void deveCadastrarAuditoriaPreenchendoDataHoraEIncrementandoMetrica() {
        Audit audit = new Audit();
        Mockito.when(repository.persist(audit)).thenReturn(Uni.createFrom().item(audit));

        Audit salvo = service.cadastrar(audit)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted()
                .getItem();

        assertNotNull(salvo.getDateTime());
        assertEquals(1.0, meterRegistry.counter("audit_registrada_count").count());
        Mockito.verify(repository).persist(audit);
    }

    @Test
    void deveListarTodasEBuscarPorCnpj() {
        Audit registro = new Audit(1L, "12345678000199", "ATIVO");
        Mockito.when(repository.listAll()).thenReturn(Uni.createFrom().item(List.of(registro)));
        Mockito.when(repository.listByCnpj("12345678000199")).thenReturn(Uni.createFrom().item(List.of(registro)));

        List<Audit> todos = service.listarTodos()
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted()
                .getItem();
        assertEquals(1, todos.size());

        List<Audit> porCnpj = service.buscarPorCnpj("12345678000199")
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted()
                .getItem();
        assertEquals(1, porCnpj.size());
        assertEquals("ATIVO", porCnpj.get(0).getStatus());
    }

    @Test
    void deveEmitirAuditoriasViaMultiStream() {
        Audit registro = new Audit(1L, "12345678000199", "INATIVO");
        Mockito.when(repository.listAll()).thenReturn(Uni.createFrom().item(List.of(registro)));

        List<Audit> itens = service.listarComoStream()
                .subscribe().withSubscriber(AssertSubscriber.create(10))
                .assertCompleted()
                .getItems();

        assertEquals(1, itens.size());
        assertEquals("INATIVO", itens.get(0).getStatus());
    }
}
