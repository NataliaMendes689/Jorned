package br.com.alura.reservasalas.users.dto;

import br.com.alura.reservasalas.users.domain.Role;

public record UsuarioResponse(Long id, String nome, String email, Role role, boolean totpAtivo) {
}
