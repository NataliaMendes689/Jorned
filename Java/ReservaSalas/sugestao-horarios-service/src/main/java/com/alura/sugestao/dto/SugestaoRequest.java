package com.alura.sugestao.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record SugestaoRequest(
        @Min(1) int capacidadeMinima,
        @NotNull LocalDateTime inicioDesejado,
        @NotNull LocalDateTime fimDesejado,
        String localizacao,
        @Min(0) @Max(8) Integer toleranciaHoras,
        @Min(1) @Max(20) Integer limiteSugestoes) {
}
