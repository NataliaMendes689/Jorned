package com.alura.sugestao.dto;

import java.time.LocalDateTime;

public record ReservaCriadaDto(
        Long id,
        Long salaId,
        String salaNome,
        Long usuarioId,
        String usuarioNome,
        LocalDateTime inicio,
        LocalDateTime fim,
        String status) {
}
