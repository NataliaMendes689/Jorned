package br.com.alura.codechella;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record IngressoDto(
        Long id,
        @NotNull Long eventoId,
        @NotNull TipoIngresso tipo,
        @NotNull @Positive Double valor,
        @PositiveOrZero int total) {

    public static IngressoDto toDto(Ingresso ingresso) {
        return new IngressoDto(
                ingresso.getId(),
                ingresso.getEventoId(),
                ingresso.getTipo(),
                ingresso.getValor(),
                ingresso.getTotal());
    }

    public Ingresso toEntity() {
        Ingresso ingresso = new Ingresso();
        ingresso.setId(this.id);
        ingresso.setEventoId(this.eventoId);
        ingresso.setTipo(this.tipo);
        ingresso.setValor(this.valor);
        ingresso.setTotal(this.total);
        return ingresso;
    }
}
