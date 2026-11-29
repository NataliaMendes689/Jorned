package br.com.alura.codechella;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record EventoDto(
        Long id,
        @NotNull TipoEvento tipo,
        @NotBlank String nome,
        @NotNull LocalDate data,
        @NotBlank String descricao) {

    public static EventoDto toDto(Evento evento) {
        return new EventoDto(
                evento.getId(),
                evento.getTipo(),
                evento.getNome(),
                evento.getData(),
                evento.getDescricao());
    }

    public Evento toEntity() {
        Evento evento = new Evento();
        evento.setId(this.id);
        evento.setNome(this.nome);
        evento.setTipo(this.tipo);
        evento.setData(this.data);
        evento.setDescricao(this.descricao);
        return evento;
    }
}
