package br.com.alura.reservasalas.users.security;

public record AuthenticatedUser(Long id, String email, String role, String jti) {
}
