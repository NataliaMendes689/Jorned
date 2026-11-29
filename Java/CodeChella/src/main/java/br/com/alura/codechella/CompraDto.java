package br.com.alura.codechella;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CompraDto(
        @NotNull Long ingressoId,
        @Positive int total) {
}
