package com.alura.reservasalas.dto;

import java.time.LocalDateTime;

public record DisponibilidadeSalaResponse(
        Long salaId,
        String salaNome,
        int capacidade,
        String localizacao,
        LocalDateTime inicio,
        LocalDateTime fim,
        boolean disponivel,
        long conflitosAtivos) {
}
