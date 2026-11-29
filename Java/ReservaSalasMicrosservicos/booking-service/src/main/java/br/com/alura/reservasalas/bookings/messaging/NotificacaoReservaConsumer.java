package br.com.alura.reservasalas.bookings.messaging;

import br.com.alura.reservasalas.bookings.event.ReservaCriadaEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.messaging.enabled", havingValue = "true", matchIfMissing = true)
public class NotificacaoReservaConsumer {

    private final Set<String> eventIdsProcessados = ConcurrentHashMap.newKeySet();
    private final List<ReservaCriadaEvent> notificacoesEnviadas = new CopyOnWriteArrayList<>();

    @RabbitListener(queues = MessagingConfig.RABBIT_QUEUE)
    public boolean consumir(ReservaCriadaEvent event) {
        if (event == null || event.eventId() == null) {
            return false;
        }
        if (!eventIdsProcessados.add(event.eventId())) {
            log.info("Evento RabbitMQ duplicado ignorado: eventId={}", event.eventId());
            return false;
        }
        notificacoesEnviadas.add(event);
        log.info("Notificacao de reserva processada: eventId={}, reservaId={}, usuario={}",
                event.eventId(), event.reservaId(), event.usuarioEmail());
        return true;
    }

    public List<ReservaCriadaEvent> listarNotificacoes() {
        return List.copyOf(notificacoesEnviadas);
    }

    public int totalProcessadas() {
        return eventIdsProcessados.size();
    }

    public void limpar() {
        eventIdsProcessados.clear();
        notificacoesEnviadas.clear();
    }
}
