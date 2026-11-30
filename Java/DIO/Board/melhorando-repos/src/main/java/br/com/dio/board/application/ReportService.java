package br.com.dio.board.application;

import br.com.dio.board.application.port.Ports.BlockLine;
import br.com.dio.board.application.port.Ports.ColumnTime;
import br.com.dio.board.application.port.Ports.ReportQueries;
import br.com.dio.board.application.port.Ports.TransactionRunner;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

/** Relatórios opcionais do desafio: tempo por coluna e bloqueios com duração e justificativas. */
public final class ReportService {

    private final ReportQueries queries;
    private final TransactionRunner tx;
    private final Clock clock;

    public ReportService(ReportQueries queries, TransactionRunner tx, Clock clock) {
        this.queries = queries;
        this.tx = tx;
        this.clock = clock;
    }

    public List<ColumnTime> timeInColumns(long boardId) {
        return tx.inTransaction(() -> queries.timeInColumns(boardId, clock.instant()));
    }

    public List<BlockLine> blocks(long boardId) {
        return tx.inTransaction(() -> queries.blocks(boardId, clock.instant()));
    }

    /** Formata segundos como {@code 1d 02h 03m 04s}, omitindo dias zerados. */
    public static String format(long seconds) {
        var d = Duration.ofSeconds(seconds);
        var base = "%02dh %02dm %02ds".formatted(d.toHoursPart(), d.toMinutesPart(), d.toSecondsPart());
        return d.toDays() > 0 ? d.toDays() + "d " + base : base;
    }
}
