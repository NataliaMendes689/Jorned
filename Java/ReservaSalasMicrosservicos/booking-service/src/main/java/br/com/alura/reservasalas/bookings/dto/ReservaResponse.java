package br.com.alura.reservasalas.bookings.dto;

import br.com.alura.reservasalas.bookings.domain.StatusReserva;

import java.time.LocalDateTime;

public record ReservaResponse(
        Long id,
        Long salaId,
        Long usuarioId,
        String usuarioEmail,
        LocalDateTime inicio,
        LocalDateTime fim,
        StatusReserva status
) {
}
