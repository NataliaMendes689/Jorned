package com.alura.sugestao.dto;

import java.time.Instant;
import java.time.LocalDateTime;

public record SugestaoAceitaEvent(
        String sugestaoId,
        Long salaId,
        String salaNome,
        Long usuarioId,
        LocalDateTime inicio,
        LocalDateTime fim,
        double pontuacao,
        String motivo,
        Long reservaId,
        String traceId,
        Instant aceitaEm) {
}
