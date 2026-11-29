package br.com.alura.codechella;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.FluxExchangeResult;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;
import reactor.netty.DisposableServer;
import reactor.netty.http.server.HttpServer;
import reactor.test.StepVerifier;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class CodechellaApplicationTests {

    private static DisposableServer mockDeepLServer;

    @Autowired
    private WebTestClient webTestClient;

    @DynamicPropertySource
    static void configureDeepLMock(DynamicPropertyRegistry registry) {
        mockDeepLServer = HttpServer.create()
                .port(0)
                .route(routes -> routes.post("/v2/translate", (request, response) ->
                        response.header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                                .sendString(Mono.just(
                                        "{\"translations\":[{\"text\":\"An unmissable event for all pop music lovers.\"}]}"))))
                .bindNow();

        registry.add("deepl.api.url", () -> "http://localhost:" + mockDeepLServer.port() + "/v2/translate");
        registry.add("deepl.api.key", () -> "test-deepl-key");
    }

    @AfterAll
    static void shutdownDeepLMock() {
        if (mockDeepLServer != null) {
            mockDeepLServer.disposeNow();
        }
    }

    @Test
    @Order(1)
    void buscarEvento() {
        EventoDto dto = new EventoDto(
                13L,
                TipoEvento.SHOW,
                "The Weeknd",
                LocalDate.parse("2025-11-02"),
                "Um show eletrizante ao ar livre com muitos efeitos especiais.");

        webTestClient.get()
                .uri("/eventos")
                .exchange()
                .expectStatus().is2xxSuccessful()
                .expectBodyList(EventoDto.class)
                .value(response -> {
                    EventoDto eventoResponse = response.get(12);
                    assertEquals(dto.id(), eventoResponse.id());
                    assertEquals(dto.tipo(), eventoResponse.tipo());
                    assertEquals(dto.nome(), eventoResponse.nome());
                    assertEquals(dto.data(), eventoResponse.data());
                    assertEquals(dto.descricao(), eventoResponse.descricao());
                });
    }

    @Test
    @Order(2)
    void cadastraNovoEvento() {
        EventoDto dto = new EventoDto(
                null,
                TipoEvento.SHOW,
                "Kiss",
                LocalDate.parse("2025-01-01"),
                "Show da melhor banda que existe");

        webTestClient.post()
                .uri("/eventos")
                .bodyValue(dto)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(EventoDto.class)
                .value(response -> {
                    assertNotNull(response.id());
                    assertEquals(dto.tipo(), response.tipo());
                    assertEquals(dto.nome(), response.nome());
                    assertEquals(dto.data(), response.data());
                    assertEquals(dto.descricao(), response.descricao());
                });
    }

    @Test
    @Order(3)
    void alterarEvento() {
        EventoDto dtoAtualizado = new EventoDto(
                5L,
                TipoEvento.CONCERTO,
                "Concerto Sinfônico",
                LocalDate.parse("2025-12-10"),
                "Apresentação especial de fim de ano da orquestra.");

        webTestClient.put()
                .uri("/eventos/5")
                .bodyValue(dtoAtualizado)
                .exchange()
                .expectStatus().isOk()
                .expectBody(EventoDto.class)
                .value(response -> {
                    assertEquals(5L, response.id());
                    assertEquals(dtoAtualizado.tipo(), response.tipo());
                    assertEquals(dtoAtualizado.nome(), response.nome());
                    assertEquals(dtoAtualizado.data(), response.data());
                    assertEquals(dtoAtualizado.descricao(), response.descricao());
                });

        webTestClient.get()
                .uri("/eventos/5")
                .exchange()
                .expectStatus().isOk()
                .expectBody(EventoDto.class)
                .value(persisted -> {
                    assertEquals("Concerto Sinfônico", persisted.nome());
                    assertEquals(TipoEvento.CONCERTO, persisted.tipo());
                });
    }

    @Test
    @Order(4)
    void excluirEvento() {
        webTestClient.delete()
                .uri("/eventos/14")
                .exchange()
                .expectStatus().isNoContent();

        webTestClient.get()
                .uri("/eventos/14")
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    @Order(5)
    void buscarEventosPorCategoriaSse() {
        FluxExchangeResult<EventoDto> result = webTestClient.get()
                .uri("/eventos/categoria/SHOW")
                .accept(MediaType.TEXT_EVENT_STREAM)
                .exchange()
                .expectStatus().isOk()
                .returnResult(EventoDto.class);

        StepVerifier.create(result.getResponseBody().take(1))
                .assertNext(evento -> {
                    assertEquals(TipoEvento.SHOW, evento.tipo());
                    assertNotNull(evento.nome());
                })
                .verifyComplete();
    }

    @Test
    @Order(6)
    void traduzirDescricaoEvento() {
        webTestClient.get()
                .uri("/eventos/1/traduzir/EN")
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .isEqualTo("An unmissable event for all pop music lovers.");
    }

    @Test
    @Order(7)
    void alterarOuExcluirEventoInexistenteRetorna404() {
        EventoDto dto = new EventoDto(
                9999L,
                TipoEvento.SHOW,
                "Inexistente",
                LocalDate.parse("2026-01-01"),
                "Evento inexistente");

        webTestClient.put()
                .uri("/eventos/9999")
                .bodyValue(dto)
                .exchange()
                .expectStatus().isNotFound();

        webTestClient.delete()
                .uri("/eventos/9999")
                .exchange()
                .expectStatus().isNotFound();
    }
}
