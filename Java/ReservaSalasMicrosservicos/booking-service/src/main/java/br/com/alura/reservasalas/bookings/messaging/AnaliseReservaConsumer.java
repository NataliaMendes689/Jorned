package br.com.alura.reservasalas.bookings.messaging;

import br.com.alura.reservasalas.bookings.event.ReservaRegistradaEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.messaging.enabled", havingValue = "true", matchIfMissing = true)
public class AnaliseReservaConsumer {

    private final Set<String> eventIdsProcessados = ConcurrentHashMap.newKeySet();
    private final AtomicLong totalMinutosReservados = new AtomicLong();

    @KafkaListener(topics = MessagingConfig.KAFKA_TOPIC, groupId = "booking-analytics-group")
    public boolean consumir(ReservaRegistradaEvent event) {
        if (event == null || event.eventId() == null) {
            return false;
        }
        if (!eventIdsProcessados.add(event.eventId())) {
            log.info("Evento Kafka duplicado ignorado: eventId={}", event.eventId());
            return false;
        }
        long acumulado = totalMinutosReservados.addAndGet(event.duracaoMinutos());
        log.info("Evento analitico processado: eventId={}, reservaId={}, totalMinutos={}",
                event.eventId(), event.reservaId(), acumulado);
        return true;
    }

    public int totalEventos() {
        return eventIdsProcessados.size();
    }

    public long totalMinutos() {
        return totalMinutosReservados.get();
    }

    public void limpar() {
        eventIdsProcessados.clear();
        totalMinutosReservados.set(0L);
    }
}
