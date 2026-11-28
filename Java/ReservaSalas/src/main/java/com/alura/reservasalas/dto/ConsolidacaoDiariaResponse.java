package com.alura.reservasalas.dto;

import com.alura.reservasalas.domain.ConsolidacaoDiaria;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ConsolidacaoDiariaResponse(
        Long id,
        LocalDate dataReferencia,
        long totalReservas,
        long totalAtivas,
        long totalCanceladas,
        long totalExpiradas,
        long totalLembretesGerados,
        String execucaoChave,
        LocalDateTime consolidadoEm) {

    public static ConsolidacaoDiariaResponse from(ConsolidacaoDiaria entity) {
        return new ConsolidacaoDiariaResponse(
                entity.getId(),
                entity.getDataReferencia(),
                entity.getTotalReservas(),
                entity.getTotalAtivas(),
                entity.getTotalCanceladas(),
                entity.getTotalExpiradas(),
                entity.getTotalLembretesGerados(),
                entity.getExecucaoChave(),
                entity.getConsolidadoEm());
    }
}
