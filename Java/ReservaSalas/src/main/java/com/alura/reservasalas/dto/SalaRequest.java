package com.alura.reservasalas.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SalaRequest(
        @NotBlank @Size(max = 100) String nome,
        @Min(1) int capacidade,
        boolean ativa,
        @Size(max = 120) String localizacao) {

    public SalaRequest(String nome, int capacidade, boolean ativa) {
        this(nome, capacidade, ativa, null);
    }
}
