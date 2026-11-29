package com.alura.agencias.service;

import com.alura.agencias.domain.Agencia;
import com.alura.agencias.domain.Endereco;
import com.alura.agencias.domain.http.AgenciaHttp;
import com.alura.agencias.exception.AgenciaNaoAtivaOuNaoEncontradaException;
import com.alura.agencias.repository.AgenciaRepository;
import com.alura.agencias.service.http.SituacaoCadastralHttpService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.smallrye.mutiny.Uni;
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

    private SimpleMeterRegistry meterRegistry;
    private AgenciaService agenciaService;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        agenciaService = new AgenciaService(agenciaRepository, meterRegistry);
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
    void deveListarBuscarAlterarEDeletarAgencia() {
        Agencia agencia = criarAgencia();
        Mockito.when(agenciaRepository.listAll()).thenReturn(Uni.createFrom().item(List.of(agencia)));
        Mockito.when(agenciaRepository.findById(1L)).thenReturn(Uni.createFrom().item(agencia));
        Mockito.when(agenciaRepository.update(Mockito.anyString(), Mockito.any(Object[].class)))
                .thenReturn(Uni.createFrom().item(1));
        Mockito.when(agenciaRepository.deleteById(1L)).thenReturn(Uni.createFrom().item(true));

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
    }

    private Agencia criarAgencia() {
        Endereco endereco = new Endereco(1L, "Rua de teste", "Logradouro de teste", "Complemento de teste", 1);
        return new Agencia(1L, "Agencia Teste", "Razao social da Agencia Teste", "123", endereco);
    }
}
