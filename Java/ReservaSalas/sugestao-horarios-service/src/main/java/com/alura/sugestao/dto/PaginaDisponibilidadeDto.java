package com.alura.sugestao.dto;

import java.util.List;

public record PaginaDisponibilidadeDto(
        List<DisponibilidadeSalaDto> conteudo,
        int pagina,
        int tamanho,
        long totalElementos,
        int totalPaginas) {
}
