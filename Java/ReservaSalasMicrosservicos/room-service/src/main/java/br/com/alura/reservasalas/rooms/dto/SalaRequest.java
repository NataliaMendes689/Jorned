package br.com.alura.reservasalas.rooms.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record SalaRequest(
        @NotBlank String nome,
        @Min(1) int capacidade,
        int andar,
        Boolean ativa
) {
}
