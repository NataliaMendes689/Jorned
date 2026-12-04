package br.com.dio.padroes.cliente;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClienteRequest(@NotBlank @Size(max = 80) String nome, @NotBlank String cep) {
}
