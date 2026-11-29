package br.com.alura.reservasalas.bookings.dto;

public record SalaResumoDto(Long id, String nome, int capacidade, int andar, boolean ativa) {
}
