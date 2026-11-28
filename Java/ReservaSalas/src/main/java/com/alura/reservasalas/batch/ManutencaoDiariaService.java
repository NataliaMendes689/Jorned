package com.alura.reservasalas.batch;

import com.alura.reservasalas.dto.ConsolidacaoDiariaResponse;
import com.alura.reservasalas.dto.ExecucaoBatchResponse;
import com.alura.reservasalas.dto.LembreteReservaResponse;
import com.alura.reservasalas.repository.ConsolidacaoDiariaRepository;
import com.alura.reservasalas.repository.LembreteReservaRepository;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.repository.JobInstanceAlreadyCompleteException;
import org.springframework.stereotype.Service;

@Service
public class ManutencaoDiariaService {

    private static final Logger log = LoggerFactory.getLogger(ManutencaoDiariaService.class);

    private final JobLauncher jobLauncher;
    private final Job manutencaoDiariaJob;
    private final ConsolidacaoDiariaRepository consolidacaoDiariaRepository;
    private final LembreteReservaRepository lembreteReservaRepository;

    public ManutencaoDiariaService(
            JobLauncher jobLauncher,
            Job manutencaoDiariaJob,
            ConsolidacaoDiariaRepository consolidacaoDiariaRepository,
            LembreteReservaRepository lembreteReservaRepository) {
        this.jobLauncher = jobLauncher;
        this.manutencaoDiariaJob = manutencaoDiariaJob;
        this.consolidacaoDiariaRepository = consolidacaoDiariaRepository;
        this.lembreteReservaRepository = lembreteReservaRepository;
    }

    public ExecucaoBatchResponse executar(LocalDateTime dataReferencia, boolean reprocessar) {
        LocalDateTime referencia = (dataReferencia != null ? dataReferencia : LocalDateTime.now())
                .truncatedTo(ChronoUnit.SECONDS);
        String dia = referencia.toLocalDate().toString();
        String execucaoChave = reprocessar
                ? dia + "-reproc-" + System.currentTimeMillis()
                : dia;

        JobParametersBuilder builder = new JobParametersBuilder()
                .addString("dataReferenciaDia", dia, true)
                .addString("dataReferenciaIso", referencia.toString(), false)
                .addString("execucaoChave", execucaoChave, false);

        if (reprocessar) {
            builder.addLong("reprocessamentoTs", System.currentTimeMillis(), true);
        }

        JobParameters params = builder.toJobParameters();
        try {
            JobExecution execution = jobLauncher.run(manutencaoDiariaJob, params);
            return new ExecucaoBatchResponse(
                    execution.getId(),
                    manutencaoDiariaJob.getName(),
                    execution.getStatus().name(),
                    dia,
                    reprocessar,
                    Instant.now());
        } catch (JobInstanceAlreadyCompleteException ex) {
            log.info("Job ManutencaoDiaria já foi concluído para o dia {} (execução idempotente).", dia);
            return new ExecucaoBatchResponse(
                    null,
                    manutencaoDiariaJob.getName(),
                    "JA_EXECUTADO_HOJE",
                    dia,
                    false,
                    Instant.now());
        } catch (Exception ex) {
            throw new IllegalStateException("Falha ao executar job ManutencaoDiaria.", ex);
        }
    }

    public List<ConsolidacaoDiariaResponse> listarConsolidacoes() {
        return consolidacaoDiariaRepository.findAll().stream()
                .map(ConsolidacaoDiariaResponse::from)
                .toList();
    }

    public List<LembreteReservaResponse> listarLembretes() {
        return lembreteReservaRepository.findAll().stream()
                .map(LembreteReservaResponse::from)
                .toList();
    }
}
