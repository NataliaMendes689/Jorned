package com.alura.reservasalas.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDateTime;

@Entity
@Table(name = "sugestoes_aceitas")
public class SugestaoAceitaRegistro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sugestao_id", nullable = false, length = 80)
    private String sugestaoId;

    @Column(name = "sala_id", nullable = false)
    private Long salaId;

    @Column(name = "sala_nome", nullable = false, length = 100)
    private String salaNome;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(nullable = false)
    private LocalDateTime inicio;

    @Column(nullable = false)
    private LocalDateTime fim;

    @Column(nullable = false)
    private double pontuacao;

    @Column(length = 250)
    private String motivo;

    @Column(name = "reserva_id")
    private Long reservaId;

    @Column(name = "trace_id", length = 64)
    private String traceId;

    @Column(name = "aceita_em", nullable = false)
    private Instant aceitaEm;

    protected SugestaoAceitaRegistro() {
    }

    public SugestaoAceitaRegistro(
            String sugestaoId,
            Long salaId,
            String salaNome,
            Long usuarioId,
            LocalDateTime inicio,
            LocalDateTime fim,
            double pontuacao,
            String motivo,
            Long reservaId,
            String traceId,
            Instant aceitaEm) {
        this.sugestaoId = sugestaoId;
        this.salaId = salaId;
        this.salaNome = salaNome;
        this.usuarioId = usuarioId;
        this.inicio = inicio;
        this.fim = fim;
        this.pontuacao = pontuacao;
        this.motivo = motivo;
        this.reservaId = reservaId;
        this.traceId = traceId;
        this.aceitaEm = aceitaEm != null ? aceitaEm : Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getSugestaoId() {
        return sugestaoId;
    }

    public Long getSalaId() {
        return salaId;
    }

    public String getSalaNome() {
        return salaNome;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public LocalDateTime getInicio() {
        return inicio;
    }

    public LocalDateTime getFim() {
        return fim;
    }

    public double getPontuacao() {
        return pontuacao;
    }

    public String getMotivo() {
        return motivo;
    }

    public Long getReservaId() {
        return reservaId;
    }

    public String getTraceId() {
        return traceId;
    }

    public Instant getAceitaEm() {
        return aceitaEm;
    }
}
