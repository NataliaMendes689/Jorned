package com.alura.reservasalas.event;

import java.time.Instant;
import java.time.LocalDateTime;

public record EventoReserva(
        String eventoId,
        String tipo,
        Long reservaId,
        Long salaId,
        String salaNome,
        Long usuarioId,
        LocalDateTime inicio,
        LocalDateTime fim,
        String status,
        String traceId,
        Instant ocorridoEm) {
}
