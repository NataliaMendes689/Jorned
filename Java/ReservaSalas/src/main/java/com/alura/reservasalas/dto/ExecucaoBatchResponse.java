package com.alura.reservasalas.dto;

import java.time.Instant;

public record ExecucaoBatchResponse(
        Long executionId,
        String jobName,
        String status,
        String dataReferencia,
        boolean reprocessado,
        Instant finalizadoEm) {
}
