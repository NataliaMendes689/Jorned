package com.alura.reservasalas.controller;

import com.alura.reservasalas.event.EventoReserva;
import com.alura.reservasalas.event.EventoReservaPublisher;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/v1/reativo/reservas")
public class EventosReservaController {

    private final EventoReservaPublisher publisher;

    public EventosReservaController(EventoReservaPublisher publisher) {
        this.publisher = publisher;
    }

    @GetMapping(value = "/eventos", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<EventoReserva>> transmitirEventos(
            @RequestParam(defaultValue = "true") boolean somenteConfirmadas) {
        return publisher.fluxoEventos(somenteConfirmadas)
                .map(evento -> ServerSentEvent.<EventoReserva>builder()
                        .id(evento.eventoId())
                        .event(evento.tipo())
                        .data(evento)
                        .build());
    }
}
