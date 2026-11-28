package com.alura.reservasalas.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.alura.reservasalas.exception.ApiExceptionHandler;
import com.alura.reservasalas.exception.ConflitoDominioException;
import com.alura.reservasalas.exception.RecursoNaoEncontradoException;
import com.alura.reservasalas.service.ReservaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ReservaController.class)
@Import(ApiExceptionHandler.class)
class ReservaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReservaService reservaService;

    @Test
    void retornaCampoInvalidoComHttp400() throws Exception {
        mockMvc.perform(post("/api/v1/reservas")
                        .contentType("application/json")
                        .content("""
                                {
                                  "salaId": 1,
                                  "usuarioId": null,
                                  "inicio": "2026-11-27T09:00:00",
                                  "fim": "2026-11-27T10:00:00"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.campo").value("usuarioId"));
    }

    @Test
    void retornaHttp404QuandoReservaNaoExiste() throws Exception {
        when(reservaService.buscar(99L))
                .thenThrow(new RecursoNaoEncontradoException("Reserva", 99L));

        mockMvc.perform(get("/api/v1/reservas/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensagem").value("Reserva com id 99 não foi encontrado."));
    }

    @Test
    void retornaHttp409ParaConflitoDeDominio() throws Exception {
        when(reservaService.buscar(3L))
                .thenThrow(new ConflitoDominioException("A sala já está ocupada."));

        mockMvc.perform(get("/api/v1/reservas/3"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.mensagem").value("A sala já está ocupada."));
    }
}
