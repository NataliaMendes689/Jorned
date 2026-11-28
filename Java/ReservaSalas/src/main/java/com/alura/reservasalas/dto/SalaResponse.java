package com.alura.reservasalas.dto;

import com.alura.reservasalas.domain.Sala;

public record SalaResponse(Long id, String nome, int capacidade, boolean ativa, String localizacao) {

    public static SalaResponse from(Sala sala) {
        return new SalaResponse(
                sala.getId(),
                sala.getNome(),
                sala.getCapacidade(),
                sala.isAtiva(),
                sala.getLocalizacao());
    }
}
