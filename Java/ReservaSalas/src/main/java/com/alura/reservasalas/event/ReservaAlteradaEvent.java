package com.alura.reservasalas.event;

public record ReservaAlteradaEvent(Long salaId, Long reservaId, String motivo) {
}
