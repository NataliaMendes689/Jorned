package com.alura.reservasalas.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDateTime;

public record SugestaoAceitaEventRequest(
        @NotBlank String sugestaoId,
        @NotNull Long salaId,
        @NotBlank String salaNome,
        @NotNull Long usuarioId,
        @NotNull LocalDateTime inicio,
        @NotNull LocalDateTime fim,
        double pontuacao,
        String motivo,
        Long reservaId,
        String traceId,
        Instant aceitaEm) {
}
