package com.alura.agencias.service;

import com.alura.agencias.domain.Agencia;
import com.alura.agencias.domain.Endereco;
import com.alura.agencias.domain.http.AgenciaHttp;
import com.alura.agencias.exception.AgenciaNaoAtivaOuNaoEncontradaException;
import com.alura.agencias.repository.AgenciaRepository;
import com.alura.agencias.service.cache.RedisCacheService;
import com.alura.agencias.service.http.SituacaoCadastralHttpService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanBuilder;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MockitoExtension.class)
class AgenciaServiceTest {

    @Mock
    SituacaoCadastralHttpService situacaoCadastralHttpService;

    @Mock
    AgenciaRepository agenciaRepository;

    @Mock
    RedisCacheService redisCacheService;

    private SimpleMeterRegistry meterRegistry;
    private ObjectMapper objectMapper;
    private AgenciaService agenciaService;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        objectMapper = new ObjectMapper();
        agenciaService = new AgenciaService(
                agenciaRepository,
                meterRegistry,
                redisCacheService,
                objectMapper,
                OpenTelemetry.noop().getTracer("test")
        );
        agenciaService.situacaoCadastralHttpService = situacaoCadastralHttpService;
    }

    @Test
    void deveNaoCadastrarQuandoClientRetornarNull() {
        Agencia agencia = criarAgencia();

        Mockito.when(situacaoCadastralHttpService.buscarPorCnpj("123"))
                .thenReturn(Uni.createFrom().nullItem());

        agenciaService.cadastrar(agencia)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertFailedWith(AgenciaNaoAtivaOuNaoEncontradaException.class);

        Mockito.verify(agenciaRepository, Mockito.never()).persist(agencia);
        assertEquals(1.0, meterRegistry.counter("agencia_nao_adicionada_count").count());
        assertEquals(0.0, meterRegistry.counter("agencia_adicionada_count").count());
    }

    @Test
    void deveNaoCadastrarQuandoClientRetornarSituacaoInativo() {
        Agencia agencia = criarAgencia();

        Mockito.when(situacaoCadastralHttpService.buscarPorCnpj("123"))
                .thenReturn(Uni.createFrom().item(
                        new AgenciaHttp("Agencia Teste", "Razao social da Agencia Teste", "123", "INATIVO")
                ));

        agenciaService.cadastrar(agencia)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertFailedWith(AgenciaNaoAtivaOuNaoEncontradaException.class);

        Mockito.verify(agenciaRepository, Mockito.never()).persist(agencia);
        assertEquals(1.0, meterRegistry.counter("agencia_nao_adicionada_count").count());
    }

    @Test
    void deveCadastrarQuandoClientRetornarSituacaoCadastralAtivo() {
        Agencia agencia = criarAgencia();

        Mockito.when(situacaoCadastralHttpService.buscarPorCnpj("123"))
                .thenReturn(Uni.createFrom().item(
                        new AgenciaHttp("Agencia Teste", "Razao social da Agencia Teste", "123", "ATIVO")
                ));
        Mockito.when(agenciaRepository.persist(agencia))
                .thenReturn(Uni.createFrom().item(agencia));

        agenciaService.cadastrar(agencia)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted();

        Mockito.verify(agenciaRepository).persist(agencia);
        assertEquals(1.0, meterRegistry.counter("agencia_adicionada_count").count());
        assertEquals(0.0, meterRegistry.counter("agencia_nao_adicionada_count").count());
    }

    @Test
    void deveBuscarPorIdNoCacheRedisQuandoPresente() throws Exception {
        Agencia agencia = criarAgencia();
        String json = objectMapper.writeValueAsString(agencia);
        Mockito.when(redisCacheService.get("agencia_1")).thenReturn(Uni.createFrom().item(json));

        Agencia resultado = agenciaService.buscarPorId(1L)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted()
                .getItem();

        assertEquals("123", resultado.getCnpj());
        Mockito.verify(agenciaRepository, Mockito.never()).findById(1L);
        assertEquals(1.0, meterRegistry.counter("agencia_busca_cache_count").count());
        assertEquals(1.0, meterRegistry.counter("agencia_cache_hit_count").count());
    }

    @Test
    void deveBuscarNoBancoEPopularCacheQuandoCacheEstiverVazio() {
        Agencia agencia = criarAgencia();
        Mockito.when(redisCacheService.get("agencia_1")).thenReturn(Uni.createFrom().nullItem());
        Mockito.when(agenciaRepository.findById(1L)).thenReturn(Uni.createFrom().item(agencia));
        Mockito.when(redisCacheService.set(Mockito.eq("agencia_1"), Mockito.anyString(), Mockito.eq(3600)))
                .thenReturn(Uni.createFrom().voidItem());

        Agencia resultado = agenciaService.buscarPorId(1L)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted()
                .getItem();

        assertEquals("123", resultado.getCnpj());
        Mockito.verify(agenciaRepository).findById(1L);
        Mockito.verify(redisCacheService).set(Mockito.eq("agencia_1"), Mockito.anyString(), Mockito.eq(3600));
        assertEquals(1.0, meterRegistry.counter("agencia_busca_cache_count").count());
        assertEquals(0.0, meterRegistry.counter("agencia_cache_hit_count").count());
    }

    @Test
    void deveFazerFallbackParaBancoQuandoRedisFalhar() {
        Agencia agencia = criarAgencia();
        Mockito.when(redisCacheService.get("agencia_1"))
                .thenReturn(Uni.createFrom().failure(new RuntimeException("Redis indisponivel")));
        Mockito.when(agenciaRepository.findById(1L)).thenReturn(Uni.createFrom().item(agencia));
        Mockito.when(redisCacheService.set(Mockito.eq("agencia_1"), Mockito.anyString(), Mockito.eq(3600)))
                .thenReturn(Uni.createFrom().failure(new RuntimeException("Redis indisponivel")));

        Agencia resultado = agenciaService.buscarPorId(1L)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted()
                .getItem();

        assertEquals("123", resultado.getCnpj());
        Mockito.verify(agenciaRepository).findById(1L);
    }

    @Test
    void deveEmitirAgenciasViaMultiStream() {
        Agencia agencia = criarAgencia();
        Mockito.when(agenciaRepository.listAll()).thenReturn(Uni.createFrom().item(List.of(agencia)));

        List<Agencia> itens = agenciaService.listarComoStream()
                .subscribe().withSubscriber(AssertSubscriber.create(10))
                .assertCompleted()
                .getItems();

        assertEquals(1, itens.size());
        assertEquals("123", itens.get(0).getCnpj());
    }

    @Test
    void deveListarBuscarAlterarEDeletarComInvalidacaoDeCache() {
        Agencia agencia = criarAgencia();
        Mockito.when(agenciaRepository.listAll()).thenReturn(Uni.createFrom().item(List.of(agencia)));
        Mockito.when(redisCacheService.get("agencia_1")).thenReturn(Uni.createFrom().nullItem());
        Mockito.when(agenciaRepository.findById(1L)).thenReturn(Uni.createFrom().item(agencia));
        Mockito.when(redisCacheService.set(Mockito.eq("agencia_1"), Mockito.anyString(), Mockito.eq(3600)))
                .thenReturn(Uni.createFrom().voidItem());
        Mockito.when(agenciaRepository.update(Mockito.anyString(), Mockito.any(Object[].class)))
                .thenReturn(Uni.createFrom().item(1));
        Mockito.when(agenciaRepository.deleteById(1L)).thenReturn(Uni.createFrom().item(true));
        Mockito.when(redisCacheService.del("agencia_1")).thenReturn(Uni.createFrom().voidItem());

        List<Agencia> todas = agenciaService.listarTodas()
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted()
                .getItem();
        assertEquals(1, todas.size());

        Agencia encontrada = agenciaService.buscarPorId(1L)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted()
                .getItem();
        assertEquals("123", encontrada.getCnpj());

        Integer atualizadas = agenciaService.alterar(agencia)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted()
                .getItem();
        assertEquals(1, atualizadas);

        Boolean deletado = agenciaService.deletar(1L)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted()
                .getItem();
        assertTrue(deletado);

        assertEquals(1.0, meterRegistry.counter("agencia_alterada_count").count());
        assertEquals(1.0, meterRegistry.counter("agencia_deletada_count").count());
        Mockito.verify(redisCacheService, Mockito.times(2)).del("agencia_1");
    }

    @Test
    void deveCriarEFinalizarSpansComScopeEmSucessoEErro() {
        Tracer tracerMock = Mockito.mock(Tracer.class);
        SpanBuilder spanBuilderMock = Mockito.mock(SpanBuilder.class);
        Span spanMock = Mockito.mock(Span.class);
        Scope scopeMock = Mockito.mock(Scope.class);

        Mockito.when(tracerMock.spanBuilder("cadastrarAgencia")).thenReturn(spanBuilderMock);
        Mockito.when(spanBuilderMock.setAttribute(Mockito.anyString(), Mockito.anyString())).thenReturn(spanBuilderMock);
        Mockito.when(spanBuilderMock.startSpan()).thenReturn(spanMock);
        Mockito.when(spanMock.makeCurrent()).thenReturn(scopeMock);

        AgenciaService serviceComTracer = new AgenciaService(
                agenciaRepository,
                meterRegistry,
                redisCacheService,
                objectMapper,
                tracerMock
        );
        serviceComTracer.situacaoCadastralHttpService = situacaoCadastralHttpService;

        Agencia agencia = criarAgencia();
        Mockito.when(situacaoCadastralHttpService.buscarPorCnpj("123"))
                .thenReturn(Uni.createFrom().item(new AgenciaHttp("Agencia Teste", "Razao social", "123", "ATIVO")))
                .thenReturn(Uni.createFrom().failure(new RuntimeException("Falha consulta externa")));
        Mockito.when(agenciaRepository.persist(agencia)).thenReturn(Uni.createFrom().item(agencia));

        serviceComTracer.cadastrar(agencia)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted();

        serviceComTracer.cadastrar(agencia)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertFailedWith(RuntimeException.class);

        Mockito.verify(spanMock).addEvent("agencia.persistida");
        Mockito.verify(spanMock).setStatus(StatusCode.ERROR, "Falha consulta externa");
        Mockito.verify(spanMock).recordException(Mockito.any(RuntimeException.class));
        Mockito.verify(spanMock, Mockito.atLeast(2)).makeCurrent();
        Mockito.verify(spanMock, Mockito.times(2)).end();
    }

    private Agencia criarAgencia() {
        Endereco endereco = new Endereco(1L, "Rua de teste", "Logradouro de teste", "Complemento de teste", 1);
        return new Agencia(1L, "Agencia Teste", "Razao social da Agencia Teste", "123", endereco);
    }
}
