package br.com.alura.reservasalas.bookings.security;

public record AuthenticatedUser(Long id, String email, String role) {
}
