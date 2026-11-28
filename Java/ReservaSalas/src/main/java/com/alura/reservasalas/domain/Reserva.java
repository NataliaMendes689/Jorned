package com.alura.reservasalas.domain;

import com.alura.reservasalas.exception.ConflitoDominioException;
import com.alura.reservasalas.exception.ValidacaoDominioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Entity
@Table(name = "reservas")
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Identificador exposto para consultar, alterar ou cancelar a reserva.

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sala_id", nullable = false)
    private Sala sala; // Sala reservada; lazy evita carregar dados da sala em toda consulta.

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario; // Pessoa responsável; lazy limita carregamentos desnecessários.

    @NotNull
    @Column(nullable = false)
    private LocalDateTime inicio; // Início incluído no intervalo de ocupação [início, fim).

    @NotNull
    @Column(nullable = false)
    private LocalDateTime fim; // Fim excluído, permitindo reservas consecutivas sem conflito.

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusReserva status; // CANCELADA permanece no histórico, mas não ocupa a sala.

    protected Reserva() {
    }

    public Reserva(Sala sala, Usuario usuario, LocalDateTime inicio, LocalDateTime fim) {
        this.sala = sala;
        this.usuario = usuario;
        validarPeriodo(inicio, fim);
        this.inicio = inicio;
        this.fim = fim;
        this.status = StatusReserva.ATIVA;
    }

    public void atualizar(Sala sala, Usuario usuario, LocalDateTime inicio, LocalDateTime fim) {
        if (status == StatusReserva.CANCELADA) {
            throw new ConflitoDominioException("Uma reserva cancelada não pode ser alterada.");
        }
        validarPeriodo(inicio, fim);
        this.sala = sala;
        this.usuario = usuario;
        this.inicio = inicio;
        this.fim = fim;
    }

    public void cancelar() {
        if (status == StatusReserva.CANCELADA) {
            throw new ConflitoDominioException("A reserva já está cancelada.");
        }
        status = StatusReserva.CANCELADA;
    }

    public boolean conflitaCom(Reserva outra) {
        return status == StatusReserva.ATIVA
                && outra.status == StatusReserva.ATIVA
                && sala.getId().equals(outra.sala.getId())
                && inicio.isBefore(outra.fim)
                && outra.inicio.isBefore(fim);
    }

    private static void validarPeriodo(LocalDateTime inicio, LocalDateTime fim) {
        if (inicio == null || fim == null) {
            throw new ValidacaoDominioException("Os horários de início e fim são obrigatórios.");
        }
        if (!fim.isAfter(inicio)) {
            throw new ValidacaoDominioException("O fim da reserva deve ser posterior ao início.");
        }
    }

    public Long getId() {
        return id;
    }

    public Sala getSala() {
        return sala;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public LocalDateTime getInicio() {
        return inicio;
    }

    public LocalDateTime getFim() {
        return fim;
    }

    public StatusReserva getStatus() {
        return status;
    }
}
