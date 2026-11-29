package br.com.alura.reservasalas.users.dto;

import br.com.alura.reservasalas.users.domain.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record RegistroRequest(
        @NotBlank String nome,
        @NotBlank @Email String email,
        @NotBlank String senha,
        Role role
) {
}
