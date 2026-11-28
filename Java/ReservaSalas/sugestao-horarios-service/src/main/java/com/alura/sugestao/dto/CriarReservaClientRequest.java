package com.alura.sugestao.dto;

import java.time.LocalDateTime;

public record CriarReservaClientRequest(
        Long salaId,
        Long usuarioId,
        LocalDateTime inicio,
        LocalDateTime fim) {
}
