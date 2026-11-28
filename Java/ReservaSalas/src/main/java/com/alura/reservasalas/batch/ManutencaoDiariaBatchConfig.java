package com.alura.reservasalas.batch;

import com.alura.reservasalas.cache.CacheInvalidationService;
import com.alura.reservasalas.domain.ConsolidacaoDiaria;
import com.alura.reservasalas.domain.LembreteReserva;
import com.alura.reservasalas.domain.Reserva;
import com.alura.reservasalas.domain.StatusReserva;
import com.alura.reservasalas.observabilidade.ReservaMetricas;
import com.alura.reservasalas.repository.ConsolidacaoDiariaRepository;
import com.alura.reservasalas.repository.LembreteReservaRepository;
import com.alura.reservasalas.repository.ReservaRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.data.RepositoryItemReader;
import org.springframework.batch.item.data.builder.RepositoryItemReaderBuilder;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class ManutencaoDiariaBatchConfig {

    private static final Logger log = LoggerFactory.getLogger(ManutencaoDiariaBatchConfig.class);
    public static final String TIPO_LEMBRETE_24H = "LEMBRETE_24H";

    @Bean
    public Job manutencaoDiariaJob(
            JobRepository jobRepository,
            Step limpezaReservasExpiradasStep,
            Step geracaoLembretesStep,
            Step consolidacaoDiariaStep) {
        return new JobBuilder("ManutencaoDiaria", jobRepository)
                .start(limpezaReservasExpiradasStep)
                .next(geracaoLembretesStep)
                .next(consolidacaoDiariaStep)
                .build();
    }

    @Bean
    public Step limpezaReservasExpiradasStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            RepositoryItemReader<Reserva> expiracaoReader,
            ItemProcessor<Reserva, Reserva> expiracaoProcessor,
            ItemWriter<Reserva> expiracaoWriter) {
        return new StepBuilder("limpezaReservasExpiradasStep", jobRepository)
                .<Reserva, Reserva>chunk(50, transactionManager)
                .reader(expiracaoReader)
                .processor(expiracaoProcessor)
                .writer(expiracaoWriter)
                .build();
    }

    @Bean
    public Step geracaoLembretesStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            RepositoryItemReader<Reserva> lembreteReader,
            ItemProcessor<Reserva, LembreteReserva> lembreteProcessor,
            ItemWriter<LembreteReserva> lembreteWriter) {
        return new StepBuilder("geracaoLembretesStep", jobRepository)
                .<Reserva, LembreteReserva>chunk(50, transactionManager)
                .reader(lembreteReader)
                .processor(lembreteProcessor)
                .writer(lembreteWriter)
                .build();
    }

    @Bean
    public Step consolidacaoDiariaStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            ReservaRepository reservaRepository,
            LembreteReservaRepository lembreteReservaRepository,
            ConsolidacaoDiariaRepository consolidacaoDiariaRepository) {
        return new StepBuilder("consolidacaoDiariaStep", jobRepository)
                .tasklet((contribution, chunkContext) -> {
                    Map<String, Object> params = chunkContext.getStepContext().getJobParameters();
                    LocalDateTime referencia = LocalDateTime.parse(String.valueOf(params.get("dataReferenciaIso")));
                    String execucaoChave = String.valueOf(params.get("execucaoChave"));
                    LocalDate dataRef = referencia.toLocalDate();

                    LocalDateTime inicioDia = dataRef.atStartOfDay();
                    LocalDateTime fimDia = dataRef.plusDays(1).atStartOfDay().minusNanos(1);

                    long totalReservas = reservaRepository.count();
                    long totalAtivas = reservaRepository.countByStatus(StatusReserva.ATIVA);
                    long totalCanceladas = reservaRepository.countByStatus(StatusReserva.CANCELADA);
                    long totalExpiradas = reservaRepository.countByStatus(StatusReserva.EXPIRADA);
                    long totalLembretes = lembreteReservaRepository.countByCriadoEmBetween(inicioDia, fimDia);

                    ConsolidacaoDiaria consolidacao = consolidacaoDiariaRepository
                            .findByDataReferencia(dataRef)
                            .map(existente -> {
                                existente.atualizarTotais(
                                        totalReservas,
                                        totalAtivas,
                                        totalCanceladas,
                                        totalExpiradas,
                                        totalLembretes,
                                        execucaoChave,
                                        referencia);
                                return existente;
                            })
                            .orElseGet(() -> new ConsolidacaoDiaria(
                                    dataRef,
                                    totalReservas,
                                    totalAtivas,
                                    totalCanceladas,
                                    totalExpiradas,
                                    totalLembretes,
                                    execucaoChave,
                                    referencia));

                    consolidacaoDiariaRepository.save(consolidacao);
                    log.info("Consolidação diária salva data={} ativas={} canceladas={} expiradas={} lembretes={}",
                            dataRef, totalAtivas, totalCanceladas, totalExpiradas, totalLembretes);
                    return RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }

    @Bean
    @StepScope
    public RepositoryItemReader<Reserva> expiracaoReader(
            ReservaRepository reservaRepository,
            @Value("#{jobParameters['dataReferenciaIso']}") String dataReferenciaIso) {
        LocalDateTime referencia = LocalDateTime.parse(dataReferenciaIso);
        return new RepositoryItemReaderBuilder<Reserva>()
                .name("expiracaoReader")
                .repository(reservaRepository)
                .methodName("findByFimBefore")
                .arguments(List.of(referencia))
                .pageSize(50)
                .sorts(Map.of("id", Sort.Direction.ASC))
                .build();
    }

    @Bean
    @StepScope
    public ItemProcessor<Reserva, Reserva> expiracaoProcessor(
            @Value("#{jobParameters['dataReferenciaIso']}") String dataReferenciaIso) {
        LocalDateTime referencia = LocalDateTime.parse(dataReferenciaIso);
        return reserva -> {
            if (reserva.getStatus() != StatusReserva.ATIVA) {
                return null;
            }
            reserva.expirar(referencia);
            return reserva;
        };
    }

    @Bean
    public ItemWriter<Reserva> expiracaoWriter(
            ReservaRepository reservaRepository,
            CacheInvalidationService cacheInvalidationService,
            ReservaMetricas metricas) {
        return chunk -> {
            if (chunk.isEmpty()) {
                return;
            }
            reservaRepository.saveAll(chunk.getItems());
            metricas.registrarExpiradas(chunk.size());
            cacheInvalidationService.invalidarDisponibilidade(null, "BATCH_EXPIRACAO");
            log.info("Lote de {} reservas expiradas processado.", chunk.size());
        };
    }

    @Bean
    @StepScope
    public RepositoryItemReader<Reserva> lembreteReader(
            ReservaRepository reservaRepository,
            @Value("#{jobParameters['dataReferenciaIso']}") String dataReferenciaIso) {
        LocalDateTime referencia = LocalDateTime.parse(dataReferenciaIso);
        return new RepositoryItemReaderBuilder<Reserva>()
                .name("lembreteReader")
                .repository(reservaRepository)
                .methodName("findByInicioBetween")
                .arguments(List.of(referencia, referencia.plusHours(24)))
                .pageSize(50)
                .sorts(Map.of("id", Sort.Direction.ASC))
                .build();
    }

    @Bean
    @StepScope
    public ItemProcessor<Reserva, LembreteReserva> lembreteProcessor(
            LembreteReservaRepository lembreteReservaRepository,
            @Value("#{jobParameters['dataReferenciaIso']}") String dataReferenciaIso,
            @Value("#{jobParameters['execucaoChave']}") String execucaoChave) {
        LocalDateTime referencia = LocalDateTime.parse(dataReferenciaIso);
        return reserva -> {
            if (reserva.getStatus() != StatusReserva.ATIVA || reserva.isLembreteEnviado()) {
                return null;
            }
            if (lembreteReservaRepository.existsByReservaIdAndTipo(reserva.getId(), TIPO_LEMBRETE_24H)) {
                return null;
            }
            return new LembreteReserva(
                    reserva.getId(),
                    reserva.getUsuario().getId(),
                    reserva.getUsuario().getEmail(),
                    reserva.getSala().getNome(),
                    reserva.getInicio(),
                    TIPO_LEMBRETE_24H,
                    referencia,
                    execucaoChave);
        };
    }

    @Bean
    public ItemWriter<LembreteReserva> lembreteWriter(
            LembreteReservaRepository lembreteReservaRepository,
            ReservaRepository reservaRepository) {
        return chunk -> {
            if (chunk.isEmpty()) {
                return;
            }
            lembreteReservaRepository.saveAll(chunk.getItems());
            List<Long> reservaIds = chunk.getItems().stream()
                    .map(LembreteReserva::getReservaId)
                    .toList();
            List<Reserva> reservas = reservaRepository.findAllById(reservaIds);
            reservas.forEach(Reserva::marcarLembreteEnviado);
            reservaRepository.saveAll(reservas);
            log.info("Lote de {} lembretes gerado e marcado nas reservas.", chunk.size());
        };
    }
}
