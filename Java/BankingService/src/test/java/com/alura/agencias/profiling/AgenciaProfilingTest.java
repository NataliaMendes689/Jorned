package com.alura.agencias.profiling;

import com.alura.agencias.domain.Agencia;
import com.alura.agencias.domain.Endereco;
import com.alura.agencias.service.AgenciaService;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jdk.jfr.Configuration;
import jdk.jfr.Recording;
import jdk.jfr.consumer.RecordedEvent;
import jdk.jfr.consumer.RecordingFile;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
class AgenciaProfilingTest {

    private static final Set<String> JVM_PROFILING_EVENTS = Set.of(
            "jdk.JavaThreadStatistics",
            "jdk.GCHeapSummary",
            "jdk.CPULoad",
            "jdk.ExecutionSample"
    );

    @InjectMock
    AgenciaService agenciaService;

    @Test
    void devePerfilarRequisicoesSimultaneasComJavaFlightRecorder() throws Exception {
        Agencia agencia = new Agencia(
                1L,
                "Agencia Centro",
                "Banco Teste S/A",
                "12345678000199",
                new Endereco(1L, "Av Paulista", "Bela Vista", "Conj 1", 100)
        );

        Mockito.when(agenciaService.listarTodas())
                .thenAnswer(inv -> Uni.createFrom().item(List.of(agencia)));
        Mockito.when(agenciaService.buscarPorId(1L))
                .thenAnswer(inv -> Uni.createFrom().item(agencia));
        Mockito.when(agenciaService.listarComoStream())
                .thenAnswer(inv -> Multi.createFrom().item(agencia));

        Path jfrPath = Path.of("target", "profiling", "banking-service-quarkus.jfr");
        Files.createDirectories(jfrPath.getParent());

        Configuration profileConfig = Configuration.getConfiguration("profile");
        try (Recording recording = new Recording(profileConfig)) {
            recording.setName("banking-service-quarkus-profile");
            recording.enable("jdk.JavaThreadStatistics").withPeriod(Duration.ofMillis(100));
            recording.enable("jdk.CPULoad").withPeriod(Duration.ofMillis(100));
            recording.start();

            String[] endpoints = {"/agencias", "/agencias/1", "/agencias/stream", "/metrics", "/q/health/live"};
            try (ExecutorService pool = Executors.newFixedThreadPool(12)) {
                List<CompletableFuture<Integer>> chamadas = new ArrayList<>();
                for (int i = 0; i < 60; i++) {
                    String endpoint = endpoints[i % endpoints.length];
                    chamadas.add(CompletableFuture.supplyAsync(
                            () -> given().when().get(endpoint).statusCode(),
                            pool
                    ));
                }
                for (CompletableFuture<Integer> chamada : chamadas) {
                    assertEquals(200, chamada.join());
                }
            }

            System.gc();
            Thread.sleep(150);
            recording.stop();
            recording.dump(jfrPath);
        }

        assertTrue(Files.exists(jfrPath), "Arquivo JFR deveria ter sido gerado em target/profiling");
        assertTrue(Files.size(jfrPath) > 0, "Arquivo JFR nao pode estar vazio");

        List<RecordedEvent> events = RecordingFile.readAllEvents(jfrPath);
        boolean temEventoProfiling = events.stream()
                .anyMatch(e -> JVM_PROFILING_EVENTS.contains(e.getEventType().getName()));
        assertTrue(temEventoProfiling, "Esperava eventos reais de profiling da JVM no .jfr");
    }
}
