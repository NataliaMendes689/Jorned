package br.com.alura.reservasalas.users.dto;

import jakarta.validation.constraints.NotBlank;

public record CodigoTotpRequest(@NotBlank String codigo) {
}
