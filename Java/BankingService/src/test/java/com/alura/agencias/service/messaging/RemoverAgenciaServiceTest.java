package com.alura.agencias.service.messaging;

import com.alura.agencias.domain.Agencia;
import com.alura.agencias.domain.Endereco;
import com.alura.agencias.repository.AgenciaRepository;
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

    private RemoverAgenciaService removerAgenciaService;

    @BeforeEach
    void setUp() {
        removerAgenciaService = new RemoverAgenciaService(agenciaRepository);
    }

    @Test
    void deveRemoverAgenciaExistenteAoReceberMensagemAvro() {
        Agencia agencia = new Agencia(
                10L,
                "Agencia Centro",
                "Banco Alura S/A",
                "12345678000199",
                new Endereco(1L, "Av Paulista", "Bela Vista", "Conj 10", 1000)
        );
        br.com.alura.Agencia avro = br.com.alura.Agencia.newBuilder()
                .setNome("Agencia Centro")
                .setRazaoSocial("Banco Alura S/A")
                .setCnpj("12345678000199")
                .setSituacaoCadastral("INATIVO")
                .setResponsavel("Sistema")
                .build();

        Mockito.when(agenciaRepository.findByCnpj("12345678000199"))
                .thenReturn(Uni.createFrom().item(agencia));
        Mockito.when(agenciaRepository.deleteById(10L))
                .thenReturn(Uni.createFrom().item(true));

        removerAgenciaService.consumirMensagem(avro)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted();

        Mockito.verify(agenciaRepository).deleteById(10L);
    }

    @Test
    void deveIgnorarQuandoMensagemForNulaOuAgenciaNaoExistir() {
        removerAgenciaService.consumirMensagem(null)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted();

        br.com.alura.Agencia avro = br.com.alura.Agencia.newBuilder()
                .setNome("Inexistente")
                .setRazaoSocial("Banco Alura S/A")
                .setCnpj("99999999000100")
                .setSituacaoCadastral("INATIVO")
                .build();

        Mockito.when(agenciaRepository.findByCnpj("99999999000100"))
                .thenReturn(Uni.createFrom().nullItem());

        removerAgenciaService.consumirMensagem(avro)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted();

        Mockito.verify(agenciaRepository, Mockito.never()).deleteById(Mockito.anyLong());
    }
}
