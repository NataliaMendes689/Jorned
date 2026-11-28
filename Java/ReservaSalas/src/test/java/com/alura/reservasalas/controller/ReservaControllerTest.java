package com.alura.reservasalas.controller;

import static org.mockito.Mockito.when;

import com.alura.reservasalas.config.ReativoConfig;
import com.alura.reservasalas.exception.ApiExceptionHandler;
import com.alura.reservasalas.exception.ConflitoDominioException;
import com.alura.reservasalas.exception.RecursoNaoEncontradoException;
import com.alura.reservasalas.service.ReservaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

@WebFluxTest(ReservaController.class)
@Import({ApiExceptionHandler.class, ReativoConfig.class})
@ActiveProfiles("test")
class ReservaControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private ReservaService reservaService;

    @Test
    void retornaCampoInvalidoComHttp400() {
        webTestClient.post()
                .uri("/api/v1/reservas")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {
                          "salaId": 1,
                          "usuarioId": null,
                          "inicio": "2026-11-27T09:00:00",
                          "fim": "2026-11-27T10:00:00"
                        }
                        """)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.campo").isEqualTo("usuarioId");
    }

    @Test
    void retornaHttp404QuandoReservaNaoExiste() {
        when(reservaService.buscar(99L))
                .thenThrow(new RecursoNaoEncontradoException("Reserva", 99L));

        webTestClient.get()
                .uri("/api/v1/reservas/99")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.status").isEqualTo(404)
                .jsonPath("$.mensagem").isEqualTo("Reserva com id 99 não foi encontrado.");
    }

    @Test
    void retornaHttp409ParaConflitoDeDominio() {
        when(reservaService.buscar(3L))
                .thenThrow(new ConflitoDominioException("A sala já está ocupada."));

        webTestClient.get()
                .uri("/api/v1/reservas/3")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                .expectBody()
                .jsonPath("$.status").isEqualTo(409)
                .jsonPath("$.mensagem").isEqualTo("A sala já está ocupada.");
    }
}
