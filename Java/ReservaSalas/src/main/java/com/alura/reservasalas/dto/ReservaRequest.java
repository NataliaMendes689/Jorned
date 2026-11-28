package com.alura.reservasalas.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record ReservaRequest(
        @NotNull Long salaId,
        @NotNull Long usuarioId,
        @NotNull LocalDateTime inicio,
        @NotNull LocalDateTime fim) {
}
