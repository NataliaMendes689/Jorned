package com.alura.reservasalas.event;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

@Component
public class EventoReservaPublisher {

    public static final String TIPO_CONFIRMADA = "RESERVA_CONFIRMADA";
    public static final String TIPO_ATUALIZADA = "RESERVA_ATUALIZADA";
    public static final String TIPO_CANCELADA = "RESERVA_CANCELADA";
    public static final String TIPO_SUGESTAO_ACEITA = "SUGESTAO_ACEITA";

    private final Sinks.Many<EventoReserva> sink = Sinks.many().replay().limit(50);

    public void publicar(EventoReserva evento) {
        sink.emitNext(evento, (signalType, emitResult) ->
                emitResult == Sinks.EmitResult.FAIL_NON_SERIALIZED);
    }

    public Flux<EventoReserva> fluxoEventos(boolean somenteConfirmadas) {
        return sink.asFlux()
                .filter(evento -> !somenteConfirmadas || TIPO_CONFIRMADA.equals(evento.tipo()));
    }
}
