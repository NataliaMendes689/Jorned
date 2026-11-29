package br.com.alura.reservasalas.users.dto;

public record Ativar2faResponse(String segredoMascarado, String segredoSetup, String otpauthUri) {
}
