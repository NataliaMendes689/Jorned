package com.alura.reservasalas.batch;

import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@ConditionalOnProperty(name = "app.batch.agendamento.habilitado", havingValue = "true", matchIfMissing = true)
public class ManutencaoDiariaScheduler {

    private static final Logger log = LoggerFactory.getLogger(ManutencaoDiariaScheduler.class);

    private final ManutencaoDiariaService manutencaoDiariaService;

    public ManutencaoDiariaScheduler(ManutencaoDiariaService manutencaoDiariaService) {
        this.manutencaoDiariaService = manutencaoDiariaService;
    }

    @Scheduled(cron = "${app.batch.manutencao.cron:0 0 2 * * *}")
    public void executarNaJanelaDeBaixaCarga() {
        log.info("Disparando job agendado ManutencaoDiaria em janela de baixa carga.");
        manutencaoDiariaService.executar(LocalDateTime.now(), false);
    }
}
