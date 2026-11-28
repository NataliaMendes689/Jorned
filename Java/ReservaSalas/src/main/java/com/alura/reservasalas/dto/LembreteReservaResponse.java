package com.alura.reservasalas.dto;

import com.alura.reservasalas.domain.LembreteReserva;
import java.time.LocalDateTime;

public record LembreteReservaResponse(
        Long id,
        Long reservaId,
        Long usuarioId,
        String usuarioEmail,
        String salaNome,
        LocalDateTime inicioReserva,
        String tipo,
        LocalDateTime criadoEm,
        String execucaoChave) {

    public static LembreteReservaResponse from(LembreteReserva entity) {
        return new LembreteReservaResponse(
                entity.getId(),
                entity.getReservaId(),
                entity.getUsuarioId(),
                entity.getUsuarioEmail(),
                entity.getSalaNome(),
                entity.getInicioReserva(),
                entity.getTipo(),
                entity.getCriadoEm(),
                entity.getExecucaoChave());
    }
}
