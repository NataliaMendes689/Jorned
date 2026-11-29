package br.com.alura.messaging;

import br.com.alura.domain.Agencia;
import br.com.alura.messaging.configuration.KafkaConfiguration;
import io.quarkus.logging.Log;
import io.smallrye.mutiny.Uni;
import io.smallrye.reactive.messaging.MutinyEmitter;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.reactive.messaging.Channel;

@ApplicationScoped
public class InativarAgenciaProducer {

    private final KafkaConfiguration kafkaConfiguration;
    private final MutinyEmitter<br.com.alura.Agencia> mutinyEmitter;
    private final String topic;

    public InativarAgenciaProducer(
            KafkaConfiguration kafkaConfiguration,
            @Channel("remover-agencia-channel") MutinyEmitter<br.com.alura.Agencia> mutinyEmitter,
            @ConfigProperty(name = "kafka.producer.topic", defaultValue = "remover-agencia-avro") String topic
    ) {
        this.kafkaConfiguration = kafkaConfiguration;
        this.mutinyEmitter = mutinyEmitter;
        this.topic = topic;
    }

    public Uni<Void> enviarMensagemKafkaConfiguration(Agencia agencia) {
        if (!deveNotificarRemocao(agencia)) {
            return Uni.createFrom().voidItem();
        }
        br.com.alura.Agencia avro = converterParaAvro(agencia);
        Log.infof("Publicando remocao Avro via Vert.x KafkaProducer: topico=%s cnpj=%s", topic, avro.getCnpj());
        return kafkaConfiguration.enviarMensagem(topic, avro);
    }

    public Uni<Void> enviarMensagemSmallRyeMutinyEmitter(Agencia agencia) {
        if (!deveNotificarRemocao(agencia)) {
            return Uni.createFrom().voidItem();
        }
        br.com.alura.Agencia avro = converterParaAvro(agencia);
        Log.infof("Publicando remocao Avro via SmallRye MutinyEmitter: cnpj=%s", avro.getCnpj());
        return mutinyEmitter.send(avro);
    }

    private boolean deveNotificarRemocao(Agencia agencia) {
        return agencia != null && "INATIVO".equalsIgnoreCase(agencia.getSituacaoCadastral());
    }

    private br.com.alura.Agencia converterParaAvro(Agencia agencia) {
        return br.com.alura.Agencia.newBuilder()
                .setNome(agencia.getNome())
                .setRazaoSocial(agencia.getRazaoSocial())
                .setCnpj(agencia.getCnpj())
                .setSituacaoCadastral(agencia.getSituacaoCadastral())
                .setResponsavel("Sistema")
                .build();
    }
}
