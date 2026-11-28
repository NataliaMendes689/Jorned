package com.alura.reservasalas.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "consolidacoes_diarias",
        uniqueConstraints = @UniqueConstraint(name = "uk_consolidacao_data", columnNames = "data_referencia"))
public class ConsolidacaoDiaria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "data_referencia", nullable = false)
    private LocalDate dataReferencia;

    @Column(name = "total_reservas", nullable = false)
    private long totalReservas;

    @Column(name = "total_ativas", nullable = false)
    private long totalAtivas;

    @Column(name = "total_canceladas", nullable = false)
    private long totalCanceladas;

    @Column(name = "total_expiradas", nullable = false)
    private long totalExpiradas;

    @Column(name = "total_lembretes_gerados", nullable = false)
    private long totalLembretesGerados;

    @Column(name = "execucao_chave", nullable = false, length = 80)
    private String execucaoChave;

    @Column(name = "consolidado_em", nullable = false)
    private LocalDateTime consolidadoEm;

    protected ConsolidacaoDiaria() {
    }

    public ConsolidacaoDiaria(
            LocalDate dataReferencia,
            long totalReservas,
            long totalAtivas,
            long totalCanceladas,
            long totalExpiradas,
            long totalLembretesGerados,
            String execucaoChave,
            LocalDateTime consolidadoEm) {
        this.dataReferencia = dataReferencia;
        atualizarTotais(
                totalReservas,
                totalAtivas,
                totalCanceladas,
                totalExpiradas,
                totalLembretesGerados,
                execucaoChave,
                consolidadoEm);
    }

    public void atualizarTotais(
            long totalReservas,
            long totalAtivas,
            long totalCanceladas,
            long totalExpiradas,
            long totalLembretesGerados,
            String execucaoChave,
            LocalDateTime consolidadoEm) {
        this.totalReservas = totalReservas;
        this.totalAtivas = totalAtivas;
        this.totalCanceladas = totalCanceladas;
        this.totalExpiradas = totalExpiradas;
        this.totalLembretesGerados = totalLembretesGerados;
        this.execucaoChave = execucaoChave;
        this.consolidadoEm = consolidadoEm;
    }

    public Long getId() {
        return id;
    }

    public LocalDate getDataReferencia() {
        return dataReferencia;
    }

    public long getTotalReservas() {
        return totalReservas;
    }

    public long getTotalAtivas() {
        return totalAtivas;
    }

    public long getTotalCanceladas() {
        return totalCanceladas;
    }

    public long getTotalExpiradas() {
        return totalExpiradas;
    }

    public long getTotalLembretesGerados() {
        return totalLembretesGerados;
    }

    public String getExecucaoChave() {
        return execucaoChave;
    }

    public LocalDateTime getConsolidadoEm() {
        return consolidadoEm;
    }
}
