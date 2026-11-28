package com.alura.sugestao.dto;

import java.time.LocalDateTime;

public record DisponibilidadeSalaDto(
        Long salaId,
        String salaNome,
        int capacidade,
        String localizacao,
        LocalDateTime inicio,
        LocalDateTime fim,
        boolean disponivel,
        long conflitosAtivos) {
}
