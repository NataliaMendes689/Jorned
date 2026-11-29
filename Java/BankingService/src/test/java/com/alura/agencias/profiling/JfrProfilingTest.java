package com.alura.agencias.profiling;

import com.alura.agencias.domain.Agencia;
import com.alura.agencias.domain.Endereco;
import com.alura.agencias.domain.http.AgenciaHttp;
import com.alura.agencias.exception.AgenciaNaoAtivaOuNaoEncontradaException;
import com.alura.agencias.repository.AgenciaRepository;
import com.alura.agencias.service.AgenciaService;
import com.alura.agencias.service.cache.RedisCacheService;
import com.alura.agencias.service.http.SituacaoCadastralHttpService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Tracer;
import io.smallrye.mutiny.Uni;
import jdk.jfr.Recording;
import jdk.jfr.consumer.RecordedEvent;
import jdk.jfr.consumer.RecordingFile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MockitoExtension.class)
class JfrProfilingTest {

    @Mock
    AgenciaRepository agenciaRepository;

    @Mock
    RedisCacheService redisCacheService;

    @Mock
    SituacaoCadastralHttpService situacaoCadastralHttpService;

    private ObjectMapper objectMapper;
    private AgenciaService agenciaService;

    @BeforeEach
    void setUp() throws Exception {
        objectMapper = new ObjectMapper();
        var constructor = AgenciaService.class.getDeclaredConstructor(
                AgenciaRepository.class,
                MeterRegistry.class,
                RedisCacheService.class,
                ObjectMapper.class,
                Tracer.class
        );
        constructor.setAccessible(true);
        agenciaService = constructor.newInstance(
                agenciaRepository,
                new SimpleMeterRegistry(),
                redisCacheService,
                objectMapper,
                OpenTelemetry.noop().getTracer("jfr-profiling-test")
        );
        var httpClientField = AgenciaService.class.getDeclaredField("situacaoCadastralHttpService");
        httpClientField.setAccessible(true);
        httpClientField.set(agenciaService, situacaoCadastralHttpService);
    }

    @Test
    void deveGravarEventosCustomizadosEJvmNoJfrSobCargaConcorrente() throws Exception {
        Agencia agenciaAtiva = criarAgencia(1L, "12345678000199");
        Agencia agenciaInativa = criarAgencia(2L, "98765432000100");
        String jsonCache = objectMapper.writeValueAsString(agenciaAtiva);

        Mockito.when(situacaoCadastralHttpService.buscarPorCnpj("12345678000199"))
                .thenReturn(Uni.createFrom().item(new AgenciaHttp("Agencia Centro", "Banco Teste S/A", "12345678000199", "ATIVO")));
        Mockito.when(situacaoCadastralHttpService.buscarPorCnpj("98765432000100"))
                .thenReturn(Uni.createFrom().item(new AgenciaHttp("Agencia Inativa", "Banco Teste S/A", "98765432000100", "INATIVO")));
        Mockito.when(agenciaRepository.persist(Mockito.any(Agencia.class)))
                .thenAnswer(inv -> Uni.createFrom().item((Agencia) inv.getArgument(0)));

        Mockito.when(redisCacheService.get("agencia_1")).thenReturn(Uni.createFrom().item(jsonCache));
        Mockito.when(redisCacheService.get("agencia_2")).thenReturn(Uni.createFrom().nullItem());
        Mockito.when(agenciaRepository.findById(2L)).thenReturn(Uni.createFrom().item(agenciaInativa));
        Mockito.when(redisCacheService.set(Mockito.eq("agencia_2"), Mockito.anyString(), Mockito.eq(3600)))
                .thenReturn(Uni.createFrom().voidItem());

        Path jfrPath = Path.of("target", "profiling", "agencia-service-unit.jfr");
        Files.createDirectories(jfrPath.getParent());

        try (Recording recording = new Recording()) {
            recording.setName("banking-service-unit-profile");
            recording.enable("com.alura.banking.AgenciaOperation");
            recording.enable("jdk.GCHeapSummary");
            recording.enable("jdk.JavaThreadStatistics").withPeriod(Duration.ofMillis(100));
            recording.start();

            // Inicializa ContextManagerProvider/Mutiny na thread principal antes da rajada concorrente
            agenciaService.buscarPorId(1L).await().indefinitely();

            try (ExecutorService pool = Executors.newFixedThreadPool(8)) {
                List<CompletableFuture<Void>> tarefas = new ArrayList<>();
                for (int i = 0; i < 20; i++) {
                    tarefas.add(CompletableFuture.runAsync(() -> {
                        agenciaService.cadastrar(agenciaAtiva).await().indefinitely();
                        try {
                            agenciaService.cadastrar(agenciaInativa).await().indefinitely();
                        } catch (AgenciaNaoAtivaOuNaoEncontradaException ignored) {
                            // Erro esperado para registrar outcome=ERROR no JFR
                        }
                        agenciaService.buscarPorId(1L).await().indefinitely();
                        agenciaService.buscarPorId(2L).await().indefinitely();
                    }, pool));
                }
                CompletableFuture.allOf(tarefas.toArray(CompletableFuture[]::new)).join();
            }

            System.gc();
            Thread.sleep(150);
            recording.stop();
            recording.dump(jfrPath);
        }

        List<RecordedEvent> events = RecordingFile.readAllEvents(jfrPath);
        List<RecordedEvent> agenciaEvents = events.stream()
                .filter(e -> "com.alura.banking.AgenciaOperation".equals(e.getEventType().getName()))
                .toList();

        assertTrue(agenciaEvents.stream().anyMatch(e ->
                "cadastrar".equals(e.getString("operation"))
                        && "SUCCESS".equals(e.getString("outcome"))));
        assertTrue(agenciaEvents.stream().anyMatch(e ->
                "cadastrar".equals(e.getString("operation"))
                        && "ERROR".equals(e.getString("outcome"))
                        && "AgenciaNaoAtivaOuNaoEncontradaException".equals(e.getString("errorType"))));
        assertTrue(agenciaEvents.stream().anyMatch(e ->
                "buscarPorId".equals(e.getString("operation"))
                        && e.getBoolean("cacheHit")
                        && "SUCCESS".equals(e.getString("outcome"))));
        assertTrue(agenciaEvents.stream().anyMatch(e ->
                "buscarPorId".equals(e.getString("operation"))
                        && !e.getBoolean("cacheHit")
                        && "SUCCESS".equals(e.getString("outcome"))));

        boolean temTelemetriaJvm = events.stream()
                .anyMatch(e -> "jdk.GCHeapSummary".equals(e.getEventType().getName())
                        || "jdk.JavaThreadStatistics".equals(e.getEventType().getName()));
        assertTrue(temTelemetriaJvm, "Esperava eventos de telemetria da JVM (GC ou Threads) no arquivo JFR");
    }

    private Agencia criarAgencia(Long id, String cnpj) {
        return new Agencia(
                id,
                "Agencia " + id,
                "Banco Teste S/A",
                cnpj,
                new Endereco(id, "Av Paulista", "Bela Vista", "Conj 1", 100)
        );
    }
}
