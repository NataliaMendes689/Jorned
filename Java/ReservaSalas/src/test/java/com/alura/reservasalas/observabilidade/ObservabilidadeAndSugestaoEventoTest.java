package com.alura.reservasalas.observabilidade;

import static org.assertj.core.api.Assertions.assertThat;

import com.alura.reservasalas.domain.Sala;
import com.alura.reservasalas.domain.Usuario;
import com.alura.reservasalas.dto.SugestaoAceitaEventRequest;
import com.alura.reservasalas.dto.SugestaoAceitaResponse;
import com.alura.reservasalas.repository.ReservaRepository;
import com.alura.reservasalas.repository.SalaRepository;
import com.alura.reservasalas.repository.SugestaoAceitaRepository;
import com.alura.reservasalas.repository.UsuarioRepository;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Instant;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ObservabilidadeAndSugestaoEventoTest {

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private SalaRepository salaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ReservaRepository reservaRepository;

    @Autowired
    private SugestaoAceitaRepository sugestaoAceitaRepository;

    @Autowired
    private MeterRegistry meterRegistry;

    private Sala sala;
    private Usuario usuario;

    @BeforeEach
    void preparar() {
        sugestaoAceitaRepository.deleteAll();
        reservaRepository.deleteAll();
        salaRepository.deleteAll();
        usuarioRepository.deleteAll();

        sala = salaRepository.save(new Sala("Sala Obs", 10, "Bloco C"));
        usuario = usuarioRepository.save(new Usuario("Eduardo", "edu@example.com"));
    }

    @Test
    void propagaHeaderCorrelacaoEExpoeMetricasDeCache() {
        webTestClient.get()
                .uri("/api/v1/observabilidade/cache")
                .header(CorrelationWebFilter.HEADER_CORRELATION_ID, "corr-teste-123")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(CorrelationWebFilter.HEADER_CORRELATION_ID, "corr-teste-123");
    }

    @Test
    void registraEventoSugestaoAceitaEIncrementaMetrica() {
        SugestaoAceitaEventRequest payload = new SugestaoAceitaEventRequest(
                "sug-001",
                sala.getId(),
                sala.getNome(),
                usuario.getId(),
                LocalDateTime.of(2026, 12, 6, 10, 0),
                LocalDateTime.of(2026, 12, 6, 11, 0),
                98.0,
                "Horário exato e capacidade ideal",
                null,
                "trace-abc-123",
                Instant.now());

        SugestaoAceitaResponse response = webTestClient.post()
                .uri("/api/v1/eventos/sugestoes-aceitas")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(payload)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(SugestaoAceitaResponse.class)
                .returnResult()
                .getResponseBody();

        assertThat(response).isNotNull();
        assertThat(response.sugestaoId()).isEqualTo("sug-001");
        assertThat(sugestaoAceitaRepository.count()).isEqualTo(1L);
        assertThat(meterRegistry.get("sugestoes.aceitas.total").counter().count()).isGreaterThanOrEqualTo(1.0);
    }
}
