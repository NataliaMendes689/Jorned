package com.alura.sugestao.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record AceitarSugestaoRequest(
        @NotNull Long salaId,
        @NotBlank String salaNome,
        @NotNull Long usuarioId,
        @NotNull LocalDateTime inicio,
        @NotNull LocalDateTime fim,
        Double pontuacao,
        String motivo,
        boolean criarReserva) {
}
