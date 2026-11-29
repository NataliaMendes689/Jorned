package br.com.alura.service;

import br.com.alura.domain.Agencia;
import br.com.alura.messaging.InativarAgenciaProducer;
import br.com.alura.repository.SituacaoCadastralRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanBuilder;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import io.quarkus.hibernate.reactive.panache.PanacheQuery;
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

@ExtendWith(MockitoExtension.class)
class SituacaoCadastralServiceTest {

    @Mock
    SituacaoCadastralRepository repository;

    @Mock
    InativarAgenciaProducer producer;

    @Mock
    PanacheQuery<Agencia> panacheQuery;

    private SimpleMeterRegistry meterRegistry;
    private SituacaoCadastralService service;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        service = new SituacaoCadastralService(
                repository,
                producer,
                meterRegistry,
                OpenTelemetry.noop().getTracer("test")
        );
    }

    @Test
    void deveCadastrarEBuscarAgencias() {
        Agencia agencia = criarAgencia("ATIVO");
        Mockito.when(repository.persist(agencia)).thenReturn(Uni.createFrom().item(agencia));
        Mockito.when(repository.findAll()).thenReturn(panacheQuery);
        Mockito.when(panacheQuery.list()).thenReturn(Uni.createFrom().item(List.of(agencia)));
        Mockito.when(repository.findByCnpj("15130254000100")).thenReturn(Uni.createFrom().item(agencia));

        service.cadastrar(agencia)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted();

        List<Agencia> todas = service.buscarTodos()
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted()
                .getItem();
        assertEquals(1, todas.size());

        List<Agencia> stream = service.buscarTodosStream()
                .subscribe().withSubscriber(AssertSubscriber.create(10))
                .assertCompleted()
                .getItems();
        assertEquals(1, stream.size());

        Agencia encontrada = service.buscarPorCnpj("15130254000100")
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted()
                .getItem();
        assertEquals("Agencia BSB", encontrada.getNome());
        assertEquals(1.0, meterRegistry.counter("situacao_cadastral_cadastrada_count").count());
    }

    @Test
    void devePublicarEventoQuandoAlterarAgenciaExistente() {
        Agencia agencia = criarAgencia("INATIVO");
        Mockito.when(repository.update(Mockito.anyString(), Mockito.any(Object[].class)))
                .thenReturn(Uni.createFrom().item(1));
        Mockito.when(producer.enviarMensagemSmallRyeMutinyEmitter(agencia))
                .thenReturn(Uni.createFrom().voidItem());

        Integer atualizadas = service.alterar(agencia)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted()
                .getItem();

        assertEquals(1, atualizadas);
        assertEquals(1.0, meterRegistry.counter("situacao_cadastral_alterada_count").count());
        assertEquals(1.0, meterRegistry.counter("situacao_cadastral_inativada_count").count());
        Mockito.verify(producer).enviarMensagemSmallRyeMutinyEmitter(agencia);
    }

    @Test
    void naoDevePublicarEventoQuandoNenhumRegistroForAlterado() {
        Agencia agencia = criarAgencia("INATIVO");
        Mockito.when(repository.update(Mockito.anyString(), Mockito.any(Object[].class)))
                .thenReturn(Uni.createFrom().item(0));

        Integer atualizadas = service.alterar(agencia)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted()
                .getItem();

        assertEquals(0, atualizadas);
        assertEquals(1.0, meterRegistry.counter("situacao_cadastral_nao_encontrada_count").count());
        Mockito.verifyNoInteractions(producer);
    }

    @Test
    void deveRegistrarSpanComScopeEStatusDeErroNaAlteracao() {
        Tracer tracerMock = Mockito.mock(Tracer.class);
        SpanBuilder spanBuilderMock = Mockito.mock(SpanBuilder.class);
        Span spanMock = Mockito.mock(Span.class);
        Scope scopeMock = Mockito.mock(Scope.class);

        Mockito.when(tracerMock.spanBuilder("alterarSituacaoCadastral")).thenReturn(spanBuilderMock);
        Mockito.when(spanBuilderMock.setAttribute(Mockito.anyString(), Mockito.anyString())).thenReturn(spanBuilderMock);
        Mockito.when(spanBuilderMock.startSpan()).thenReturn(spanMock);
        Mockito.when(spanMock.makeCurrent()).thenReturn(scopeMock);

        SituacaoCadastralService serviceComTracer = new SituacaoCadastralService(
                repository,
                producer,
                meterRegistry,
                tracerMock
        );

        Agencia agencia = criarAgencia("INATIVO");
        Mockito.when(repository.update(Mockito.anyString(), Mockito.any(Object[].class)))
                .thenReturn(Uni.createFrom().item(1))
                .thenReturn(Uni.createFrom().failure(new RuntimeException("Erro DB")));
        Mockito.when(producer.enviarMensagemSmallRyeMutinyEmitter(agencia))
                .thenReturn(Uni.createFrom().voidItem());

        serviceComTracer.alterar(agencia)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted();

        serviceComTracer.alterar(agencia)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertFailedWith(RuntimeException.class);

        Mockito.verify(spanMock).addEvent("situacao_cadastral.atualizada");
        Mockito.verify(spanMock).setStatus(StatusCode.ERROR, "Erro DB");
        Mockito.verify(spanMock).recordException(Mockito.any(RuntimeException.class));
        Mockito.verify(spanMock, Mockito.atLeast(2)).makeCurrent();
        Mockito.verify(spanMock, Mockito.times(2)).end();
    }

    private Agencia criarAgencia(String situacao) {
        return new Agencia(1L, "Agencia BSB", "Asa Norte AGENCIA BSB", "15130254000100", situacao);
    }
}
