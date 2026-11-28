package com.alura.reservasalas.dto;

import java.util.List;

public record PaginaDisponibilidadeResponse(
        List<DisponibilidadeSalaResponse> conteudo,
        int pagina,
        int tamanho,
        long totalElementos,
        int totalPaginas) {
}
