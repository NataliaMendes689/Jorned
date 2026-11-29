package br.com.alura.reservasalas.bookings.event;

import br.com.alura.reservasalas.bookings.domain.StatusReserva;

import java.time.Instant;

public record ReservaRegistradaEvent(
        String eventId,
        String versao,
        Long reservaId,
        Long salaId,
        Long usuarioId,
        long duracaoMinutos,
        StatusReserva status,
        Instant ocorridoEm
) {
}
