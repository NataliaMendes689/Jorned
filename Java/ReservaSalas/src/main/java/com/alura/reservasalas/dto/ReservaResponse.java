package com.alura.reservasalas.dto;

import com.alura.reservasalas.domain.Reserva;
import com.alura.reservasalas.domain.StatusReserva;
import java.time.LocalDateTime;

public record ReservaResponse(
        Long id,
        Long salaId,
        String salaNome,
        Long usuarioId,
        String usuarioNome,
        LocalDateTime inicio,
        LocalDateTime fim,
        StatusReserva status) {

    public static ReservaResponse from(Reserva reserva) {
        return new ReservaResponse(
                reserva.getId(),
                reserva.getSala().getId(),
                reserva.getSala().getNome(),
                reserva.getUsuario().getId(),
                reserva.getUsuario().getNome(),
                reserva.getInicio(),
                reserva.getFim(),
                reserva.getStatus());
    }
}
