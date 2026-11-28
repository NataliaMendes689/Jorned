package com.alura.reservasalas.observabilidade;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

@Component
public class ReservaMetricas {

    private final MeterRegistry meterRegistry;

    public ReservaMetricas(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void registrarCriada(String salaNome) {
        Counter.builder("reservas.criadas.total")
                .description("Total de reservas criadas com sucesso")
                .tag("sala", normalizarTag(salaNome))
                .tag("status", "ATIVA")
                .register(meterRegistry)
                .increment();
    }

    public void registrarCancelada(String salaNome) {
        Counter.builder("reservas.canceladas.total")
                .description("Total de reservas canceladas")
                .tag("sala", normalizarTag(salaNome))
                .tag("status", "CANCELADA")
                .register(meterRegistry)
                .increment();
    }

    public void registrarConflito(String salaNome, String motivo) {
        Counter.builder("reservas.conflitos.total")
                .description("Total de conflitos de domínio em reservas")
                .tag("sala", normalizarTag(salaNome))
                .tag("motivo", normalizarTag(motivo))
                .register(meterRegistry)
                .increment();
    }

    public void registrarExpiradas(int quantidade) {
        if (quantidade <= 0) {
            return;
        }
        Counter.builder("reservas.expiradas.total")
                .description("Total de reservas expiradas pelo job de manutenção")
                .register(meterRegistry)
                .increment(quantidade);
    }

    public void registrarSugestaoAceita(String salaNome) {
        Counter.builder("sugestoes.aceitas.total")
                .description("Total de eventos SugestaoAceita recebidos")
                .tag("sala", normalizarTag(salaNome))
                .register(meterRegistry)
                .increment();
    }

    public void registrarLatencia(String operacao, String status, long duracaoNanos) {
        Timer.builder("reservas.operacao.latencia")
                .description("Latência das operações de reserva e disponibilidade")
                .tag("operacao", normalizarTag(operacao))
                .tag("status", normalizarTag(status))
                .register(meterRegistry)
                .record(duracaoNanos, TimeUnit.NANOSECONDS);
    }

    private static String normalizarTag(String valor) {
        return (valor == null || valor.isBlank()) ? "desconhecido" : valor.trim();
    }
}
