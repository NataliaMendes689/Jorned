package br.com.alurafood.avaliacao.avaliacao.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record AvaliacaoRegistroDto(
        Long pagamentoId,
        Long pedidoId,
        String nomeCliente,
        BigDecimal valor,
        StatusPagamento statusPagamento,
        Instant criadoEm
) {
}
