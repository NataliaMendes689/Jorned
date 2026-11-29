package com.alura.agencias.service.messaging;

import com.alura.agencias.domain.Agencia;
import com.alura.agencias.domain.Endereco;
import com.alura.agencias.repository.AgenciaRepository;
import com.alura.agencias.service.cache.RedisCacheService;
import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.helpers.test.UniAssertSubscriber;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RemoverAgenciaServiceTest {

    @Mock
    AgenciaRepository agenciaRepository;

    @Mock
    RedisCacheService redisCacheService;

    private RemoverAgenciaService removerAgenciaService;

    @BeforeEach
    void setUp() {
        removerAgenciaService = new RemoverAgenciaService(agenciaRepository, redisCacheService);
    }

    @Test
    void deveRemoverAgenciaExistenteEInvalidarCacheAoReceberMensagemAvro() {
        Agencia agencia = criarAgencia();
        br.com.alura.Agencia avro = criarMensagemAvro("12345678000199");

        Mockito.when(agenciaRepository.findByCnpj("12345678000199"))
                .thenReturn(Uni.createFrom().item(agencia));
        Mockito.when(agenciaRepository.deleteById(10L))
                .thenReturn(Uni.createFrom().item(true));
        Mockito.when(redisCacheService.del("agencia_10"))
                .thenReturn(Uni.createFrom().voidItem());

        removerAgenciaService.consumirMensagem(avro)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted();

        Mockito.verify(agenciaRepository).deleteById(10L);
        Mockito.verify(redisCacheService).del("agencia_10");
    }

    @Test
    void deveConcluirRemocaoMesmoSeInvalidacaoRedisFalhar() {
        Agencia agencia = criarAgencia();
        br.com.alura.Agencia avro = criarMensagemAvro("12345678000199");

        Mockito.when(agenciaRepository.findByCnpj("12345678000199"))
                .thenReturn(Uni.createFrom().item(agencia));
        Mockito.when(agenciaRepository.deleteById(10L))
                .thenReturn(Uni.createFrom().item(true));
        Mockito.when(redisCacheService.del("agencia_10"))
                .thenReturn(Uni.createFrom().failure(new RuntimeException("Redis indisponivel")));

        removerAgenciaService.consumirMensagem(avro)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted();

        Mockito.verify(agenciaRepository).deleteById(10L);
        Mockito.verify(redisCacheService).del("agencia_10");
    }

    @Test
    void deveIgnorarQuandoMensagemForNulaOuAgenciaNaoExistir() {
        removerAgenciaService.consumirMensagem(null)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted();

        br.com.alura.Agencia avro = criarMensagemAvro("99999999000100");

        Mockito.when(agenciaRepository.findByCnpj("99999999000100"))
                .thenReturn(Uni.createFrom().nullItem());

        removerAgenciaService.consumirMensagem(avro)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted();

        Mockito.verify(agenciaRepository, Mockito.never()).deleteById(Mockito.anyLong());
        Mockito.verifyNoInteractions(redisCacheService);
    }

    private Agencia criarAgencia() {
        return new Agencia(
                10L,
                "Agencia Centro",
                "Banco Alura S/A",
                "12345678000199",
                new Endereco(1L, "Av Paulista", "Bela Vista", "Conj 10", 1000)
        );
    }

    private br.com.alura.Agencia criarMensagemAvro(String cnpj) {
        return br.com.alura.Agencia.newBuilder()
                .setNome("Agencia Centro")
                .setRazaoSocial("Banco Alura S/A")
                .setCnpj(cnpj)
                .setSituacaoCadastral("INATIVO")
                .setResponsavel("Sistema")
                .build();
    }
}
