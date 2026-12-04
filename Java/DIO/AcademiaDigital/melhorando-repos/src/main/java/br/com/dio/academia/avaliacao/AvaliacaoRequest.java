package br.com.dio.academia.avaliacao;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Peso em quilos e altura em metros. */
public record AvaliacaoRequest(
        @NotNull @Positive Long alunoId,
        @NotNull @DecimalMin("20.0") @DecimalMax("400.0") Double peso,
        @NotNull @DecimalMin("0.5") @DecimalMax("2.6") Double altura) {
}
