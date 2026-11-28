package com.alura.sugestao.dto;

import java.time.LocalDateTime;

public record SugestaoHorarioResponse(
        String sugestaoId,
        Long salaId,
        String salaNome,
        int capacidade,
        String localizacao,
        LocalDateTime inicio,
        LocalDateTime fim,
        long deslocamentoMinutos,
        double pontuacao,
        String motivo) {
}
