package br.com.alura.reservasalas.bookings.event;

import java.time.Instant;
import java.time.LocalDateTime;

public record ReservaCriadaEvent(
        String eventId,
        String versao,
        Long reservaId,
        Long salaId,
        Long usuarioId,
        String usuarioEmail,
        LocalDateTime inicio,
        LocalDateTime fim,
        Instant ocorridoEm
) {
}
