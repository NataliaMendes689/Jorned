package br.com.dio.bootcamp;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * {@link Clock} controlado à mão, para simular a passagem dos dias em testes e na demonstração.
 */
public final class RelogioManual extends Clock {

    private Instant instante;
    private final ZoneId zona;

    public RelogioManual(LocalDate dia, ZoneId zona) {
        this(dia.atStartOfDay(zona).plusHours(12).toInstant(), zona);
    }

    private RelogioManual(Instant instante, ZoneId zona) {
        this.instante = instante;
        this.zona = zona;
    }

    /** Avança o relógio a quantidade de dias informada. */
    public void avancarDias(long dias) {
        instante = instante.plus(Duration.ofDays(dias));
    }

    @Override
    public ZoneId getZone() {
        return zona;
    }

    @Override
    public Clock withZone(ZoneId novaZona) {
        return new RelogioManual(instante, novaZona);
    }

    @Override
    public Instant instant() {
        return instante;
    }
}
