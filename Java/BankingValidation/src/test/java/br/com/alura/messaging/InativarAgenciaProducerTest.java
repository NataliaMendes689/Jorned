package br.com.alura.messaging;

import br.com.alura.domain.Agencia;
import br.com.alura.messaging.configuration.KafkaConfiguration;
import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.helpers.test.UniAssertSubscriber;
import io.smallrye.reactive.messaging.MutinyEmitter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class InativarAgenciaProducerTest {

    @Mock
    KafkaConfiguration kafkaConfiguration;

    @Mock
    MutinyEmitter<br.com.alura.Agencia> mutinyEmitter;

    private InativarAgenciaProducer producer;

    @BeforeEach
    void setUp() {
        producer = new InativarAgenciaProducer(kafkaConfiguration, mutinyEmitter, "remover-agencia-avro");
    }

    @Test
    void deveEnviarMensagemAvroQuandoSituacaoForInativo() {
        Agencia agencia = new Agencia(1L, "Agencia BSB", "Asa Norte AGENCIA BSB", "15130254000100", "INATIVO");
        Mockito.when(mutinyEmitter.send(Mockito.any(br.com.alura.Agencia.class)))
                .thenReturn(Uni.createFrom().voidItem());
        Mockito.when(kafkaConfiguration.enviarMensagem(Mockito.eq("remover-agencia-avro"), Mockito.any(br.com.alura.Agencia.class)))
                .thenReturn(Uni.createFrom().voidItem());

        producer.enviarMensagemSmallRyeMutinyEmitter(agencia)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted();

        producer.enviarMensagemKafkaConfiguration(agencia)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted();

        Mockito.verify(mutinyEmitter).send(Mockito.any(br.com.alura.Agencia.class));
        Mockito.verify(kafkaConfiguration).enviarMensagem(Mockito.eq("remover-agencia-avro"), Mockito.any(br.com.alura.Agencia.class));
    }

    @Test
    void naoDeveEnviarMensagemQuandoSituacaoNaoForInativoOuNula() {
        Agencia ativa = new Agencia(1L, "Agencia BSB", "Asa Norte AGENCIA BSB", "15130254000100", "ATIVO");
        Agencia semSituacao = new Agencia(2L, "Agencia BSB", "Asa Norte AGENCIA BSB", "15130254000100", null);

        producer.enviarMensagemSmallRyeMutinyEmitter(ativa)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted();
        producer.enviarMensagemKafkaConfiguration(ativa)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted();
        producer.enviarMensagemSmallRyeMutinyEmitter(semSituacao)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted();
        producer.enviarMensagemSmallRyeMutinyEmitter(null)
                .subscribe().withSubscriber(UniAssertSubscriber.create())
                .assertCompleted();

        Mockito.verifyNoInteractions(mutinyEmitter, kafkaConfiguration);
    }
}
