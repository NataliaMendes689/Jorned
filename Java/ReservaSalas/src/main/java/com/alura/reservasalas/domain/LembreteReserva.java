package com.alura.reservasalas.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "lembretes_reserva",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_lembrete_reserva_tipo",
                columnNames = {"reserva_id", "tipo"}))
public class LembreteReserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reserva_id", nullable = false)
    private Long reservaId;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "usuario_email", nullable = false, length = 254)
    private String usuarioEmail;

    @Column(name = "sala_nome", nullable = false, length = 100)
    private String salaNome;

    @Column(name = "inicio_reserva", nullable = false)
    private LocalDateTime inicioReserva;

    @Column(nullable = false, length = 40)
    private String tipo;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    @Column(name = "execucao_chave", nullable = false, length = 80)
    private String execucaoChave;

    protected LembreteReserva() {
    }

    public LembreteReserva(
            Long reservaId,
            Long usuarioId,
            String usuarioEmail,
            String salaNome,
            LocalDateTime inicioReserva,
            String tipo,
            LocalDateTime criadoEm,
            String execucaoChave) {
        this.reservaId = reservaId;
        this.usuarioId = usuarioId;
        this.usuarioEmail = usuarioEmail;
        this.salaNome = salaNome;
        this.inicioReserva = inicioReserva;
        this.tipo = tipo;
        this.criadoEm = criadoEm;
        this.execucaoChave = execucaoChave;
    }

    public Long getId() {
        return id;
    }

    public Long getReservaId() {
        return reservaId;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public String getUsuarioEmail() {
        return usuarioEmail;
    }

    public String getSalaNome() {
        return salaNome;
    }

    public LocalDateTime getInicioReserva() {
        return inicioReserva;
    }

    public String getTipo() {
        return tipo;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public String getExecucaoChave() {
        return execucaoChave;
    }
}
