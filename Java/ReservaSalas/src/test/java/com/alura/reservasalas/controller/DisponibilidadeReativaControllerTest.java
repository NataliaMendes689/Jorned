package com.alura.reservasalas.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.alura.reservasalas.domain.Reserva;
import com.alura.reservasalas.domain.Sala;
import com.alura.reservasalas.domain.Usuario;
import com.alura.reservasalas.dto.DisponibilidadeSalaResponse;
import com.alura.reservasalas.dto.PaginaDisponibilidadeResponse;
import com.alura.reservasalas.dto.ReservaRequest;
import com.alura.reservasalas.event.EventoReserva;
import com.alura.reservasalas.event.EventoReservaPublisher;
import com.alura.reservasalas.repository.ReservaRepository;
import com.alura.reservasalas.repository.SalaRepository;
import com.alura.reservasalas.repository.UsuarioRepository;
import com.alura.reservasalas.service.ReservaService;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class DisponibilidadeReativaControllerTest {

    @LocalServerPort
    private int port;

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private SalaRepository salaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ReservaRepository reservaRepository;

    @Autowired
    private ReservaService reservaService;

    private Sala salaLivre;
    private Sala salaOcupada;
    private Usuario usuario;

    @BeforeEach
    void preparar() {
        reservaRepository.deleteAll();
        salaRepository.deleteAll();
        usuarioRepository.deleteAll();

        salaLivre = salaRepository.save(new Sala("Sala Alfa", 12, "Bloco A"));
        salaOcupada = salaRepository.save(new Sala("Sala Beta", 8, "Bloco B"));
        usuario = usuarioRepository.save(new Usuario("Carla", "carla@example.com"));

        LocalDateTime inicio = LocalDateTime.of(2026, 12, 1, 14, 0);
        LocalDateTime fim = LocalDateTime.of(2026, 12, 1, 15, 0);
        reservaRepository.save(new Reserva(salaOcupada, usuario, inicio, fim));
    }

    @Test
    void consultaDisponibilidadePaginadaComFiltros() {
        PaginaDisponibilidadeResponse pagina = webTestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/v1/reativo/disponibilidade")
                        .queryParam("inicio", "2026-12-01T14:00:00")
                        .queryParam("fim", "2026-12-01T15:00:00")
                        .queryParam("capacidadeMinima", 8)
                        .queryParam("page", 0)
                        .queryParam("size", 10)
                        .build())
                .exchange()
                .expectStatus().isOk()
                .expectBody(PaginaDisponibilidadeResponse.class)
                .returnResult()
                .getResponseBody();

        assertThat(pagina).isNotNull();
        assertThat(pagina.totalElementos()).isEqualTo(2);
        assertThat(pagina.conteudo())
                .anySatisfy(item -> {
                    assertThat(item.salaId()).isEqualTo(salaLivre.getId());
                    assertThat(item.disponivel()).isTrue();
                    assertThat(item.conflitosAtivos()).isZero();
                })
                .anySatisfy(item -> {
                    assertThat(item.salaId()).isEqualTo(salaOcupada.getId());
                    assertThat(item.disponivel()).isFalse();
                    assertThat(item.conflitosAtivos()).isEqualTo(1L);
                });
    }

    @Test
    void transmiteStreamNdjsonComBackpressure() {
        Flux<DisponibilidadeSalaResponse> stream = webTestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/v1/reativo/disponibilidade/stream")
                        .queryParam("inicio", "2026-12-01T14:00:00")
                        .queryParam("fim", "2026-12-01T15:00:00")
                        .queryParam("localizacao", "Bloco A")
                        .build())
                .accept(MediaType.APPLICATION_NDJSON)
                .exchange()
                .expectStatus().isOk()
                .returnResult(DisponibilidadeSalaResponse.class)
                .getResponseBody();

        StepVerifier.create(stream)
                .assertNext(item -> {
                    assertThat(item.salaNome()).isEqualTo("Sala Alfa");
                    assertThat(item.disponivel()).isTrue();
                })
                .verifyComplete();
    }

    @Test
    void retornaErroReativoQuandoPeriodoInvalido() {
        webTestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/v1/reativo/disponibilidade")
                        .queryParam("inicio", "2026-12-01T16:00:00")
                        .queryParam("fim", "2026-12-01T15:00:00")
                        .build())
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.mensagem").value(msg -> assertThat(msg.toString()).contains("posterior"));
    }

    @Test
    void transmiteEventosConfirmadosViaSse() {
        reservaService.criar(new ReservaRequest(
                salaLivre.getId(),
                usuario.getId(),
                LocalDateTime.of(2026, 12, 2, 10, 0),
                LocalDateTime.of(2026, 12, 2, 11, 0)));

        Flux<EventoReserva> eventos = webTestClient.get()
                .uri("/api/v1/reativo/reservas/eventos?somenteConfirmadas=true")
                .accept(MediaType.TEXT_EVENT_STREAM)
                .exchange()
                .expectStatus().isOk()
                .returnResult(EventoReserva.class)
                .getResponseBody()
                .filter(e -> salaLivre.getId().equals(e.salaId()))
                .take(1);

        StepVerifier.create(eventos)
                .assertNext(evento -> {
                    assertThat(evento.tipo()).isEqualTo(EventoReservaPublisher.TIPO_CONFIRMADA);
                    assertThat(evento.salaNome()).isEqualTo("Sala Alfa");
                })
                .verifyComplete();
    }
}
