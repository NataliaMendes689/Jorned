package com.alura.reservasalas.dto;

import com.alura.reservasalas.domain.SugestaoAceitaRegistro;
import java.time.Instant;
import java.time.LocalDateTime;

public record SugestaoAceitaResponse(
        Long id,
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

    public static SugestaoAceitaResponse from(SugestaoAceitaRegistro registro) {
        return new SugestaoAceitaResponse(
                registro.getId(),
                registro.getSugestaoId(),
                registro.getSalaId(),
                registro.getSalaNome(),
                registro.getUsuarioId(),
                registro.getInicio(),
                registro.getFim(),
                registro.getPontuacao(),
                registro.getMotivo(),
                registro.getReservaId(),
                registro.getTraceId(),
                registro.getAceitaEm());
    }
}
