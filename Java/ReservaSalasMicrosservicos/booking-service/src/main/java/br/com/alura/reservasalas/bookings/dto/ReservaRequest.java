package br.com.alura.reservasalas.bookings.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record ReservaRequest(
        @NotNull Long salaId,
        @NotNull @Future LocalDateTime inicio,
        @NotNull @Future LocalDateTime fim
) {
}
