package br.com.alura.reservasalas.bookings.event;

import br.com.alura.reservasalas.bookings.messaging.MessagingConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReservaEventRelay {

    private final RabbitTemplate rabbitTemplate;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void aoCriarReserva(ReservaCriadaEvent event) {
        rabbitTemplate.convertAndSend(MessagingConfig.RABBIT_EXCHANGE, MessagingConfig.RABBIT_ROUTING_KEY, event);
        log.info("Evento ReservaCriada publicado no RabbitMQ: eventId={}, reservaId={}", event.eventId(), event.reservaId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void aoRegistrarReserva(ReservaRegistradaEvent event) {
        kafkaTemplate.send(MessagingConfig.KAFKA_TOPIC, String.valueOf(event.salaId()), event);
        log.info("Evento ReservaRegistrada publicado no Kafka: eventId={}, reservaId={}, salaId={}",
                event.eventId(), event.reservaId(), event.salaId());
    }
}
