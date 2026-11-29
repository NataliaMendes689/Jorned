package br.com.alura.reservasalas.rooms.dto;

public record SalaResponse(Long id, String nome, int capacidade, int andar, boolean ativa) {
}
