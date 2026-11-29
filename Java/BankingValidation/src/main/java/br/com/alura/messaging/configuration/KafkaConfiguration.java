package br.com.alura.messaging.configuration;

import br.com.alura.Agencia;
import io.smallrye.mutiny.Uni;
import io.vertx.core.Vertx;
import io.vertx.kafka.client.producer.KafkaProducer;
import io.vertx.kafka.client.producer.KafkaProducerRecord;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.Config;

import java.util.HashMap;
import java.util.Map;

@ApplicationScoped
public class KafkaConfiguration {

    private final Vertx vertx;
    private final String kafkaHost;
    private final String schemaRegistryUrl;
    private volatile KafkaProducer<String, Agencia> producer;

    public KafkaConfiguration(Vertx vertx, Config config) {
        this.vertx = vertx;
        this.kafkaHost = config.getOptionalValue("kafka.producer.host", String.class)
                .orElse("localhost:9092");
        this.schemaRegistryUrl = config.getOptionalValue("kafka.schema.registry.url", String.class)
                .orElse("http://localhost:8081");
    }

    private KafkaProducer<String, Agencia> getOrCreateProducer() {
        if (producer == null) {
            synchronized (this) {
                if (producer == null) {
                    Map<String, String> props = new HashMap<>();
                    props.put("bootstrap.servers", kafkaHost);
                    props.put("key.serializer", "org.apache.kafka.common.serialization.StringSerializer");
                    props.put("value.serializer", "io.confluent.kafka.serializers.KafkaAvroSerializer");
                    props.put("schema.registry.url", schemaRegistryUrl);
                    producer = KafkaProducer.create(vertx, props);
                }
            }
        }
        return producer;
    }

    public Uni<Void> enviarMensagem(String topico, Agencia value) {
        KafkaProducerRecord<String, Agencia> record = KafkaProducerRecord.create(topico, value);
        return Uni.createFrom().emitter(emitter ->
                getOrCreateProducer().send(record, metadata -> {
                    if (metadata.succeeded()) {
                        emitter.complete(null);
                    } else {
                        emitter.fail(metadata.cause());
                    }
                })
        );
    }

    @PreDestroy
    void close() {
        if (producer != null) {
            producer.close();
        }
    }
}
