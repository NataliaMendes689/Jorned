package com.alura.sugestao;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.alura.sugestao.client.ReservaSalasClient;
import com.alura.sugestao.dto.DisponibilidadeSalaDto;
import com.alura.sugestao.dto.PaginaDisponibilidadeDto;
import com.alura.sugestao.dto.ReservaCriadaDto;
import com.alura.sugestao.dto.SugestaoAceitaEvent;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import java.time.LocalDateTime;
import java.util.List;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.junit.jupiter.api.Test;

@QuarkusTest
class SugestaoResourceTest {

    @InjectMock
    @RestClient
    ReservaSalasClient reservaSalasClient;

    @Test
    void priorizaHorarioExatoAderenciaCapacidadeELocalizacao() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 15, 10, 0);
        LocalDateTime fim = LocalDateTime.of(2026, 12, 15, 11, 0);

        PaginaDisponibilidadeDto exata = new PaginaDisponibilidadeDto(
                List.of(
                        new DisponibilidadeSalaDto(1L, "Sala Ocupada", 10, "Bloco A", inicio, fim, false, 1),
                        new DisponibilidadeSalaDto(2L, "Sala Grande", 25, "Bloco A", inicio, fim, true, 0),
                        new DisponibilidadeSalaDto(3L, "Sala Ideal", 10, "Bloco A", inicio, fim, true, 0)),
                0, 20, 3, 1);

        when(reservaSalasClient.consultarDisponibilidade(
                eq(inicio.toString()), eq(fim.toString()), eq(10), eq("Bloco A"), anyInt(), anyInt()))
                .thenReturn(exata);
        when(reservaSalasClient.consultarDisponibilidade(
                anyString(), anyString(), eq(10), eq("Bloco A"), anyInt(), anyInt()))
                .thenAnswer(inv -> {
                    String reqInicio = inv.getArgument(0);
                    if (inicio.toString().equals(reqInicio)) {
                        return exata;
                    }
                    return new PaginaDisponibilidadeDto(List.of(), 0, 20, 0, 0);
                });

        given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "capacidadeMinima": 10,
                          "inicioDesejado": "2026-12-15T10:00:00",
                          "fimDesejado": "2026-12-15T11:00:00",
                          "localizacao": "Bloco A",
                          "toleranciaHoras": 1,
                          "limiteSugestoes": 5
                        }
                        """)
                .when()
                .post("/api/v1/sugestoes")
                .then()
                .statusCode(200)
                .body("$", hasSize(2))
                .body("[0].salaNome", equalTo("Sala Ideal"))
                .body("[0].pontuacao", greaterThan(100.0f))
                .body("[1].salaNome", equalTo("Sala Grande"));
    }

    @Test
    void usaFallbackQuandoLocalizacaoNaoTemSalasDisponiveis() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 15, 14, 0);
        LocalDateTime fim = LocalDateTime.of(2026, 12, 15, 15, 0);

        when(reservaSalasClient.consultarDisponibilidade(
                anyString(), anyString(), eq(5), eq("Bloco Z"), anyInt(), anyInt()))
                .thenReturn(new PaginaDisponibilidadeDto(List.of(), 0, 20, 0, 0));

        when(reservaSalasClient.consultarDisponibilidade(
                eq(inicio.toString()), eq(fim.toString()), eq(5), isNull(), anyInt(), anyInt()))
                .thenReturn(new PaginaDisponibilidadeDto(
                        List.of(new DisponibilidadeSalaDto(9L, "Sala Reserva", 6, "Bloco C", inicio, fim, true, 0)),
                        0, 20, 1, 1));

        given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "capacidadeMinima": 5,
                          "inicioDesejado": "2026-12-15T14:00:00",
                          "fimDesejado": "2026-12-15T15:00:00",
                          "localizacao": "Bloco Z",
                          "toleranciaHoras": 0
                        }
                        """)
                .when()
                .post("/api/v1/sugestoes")
                .then()
                .statusCode(200)
                .body("$", hasSize(1))
                .body("[0].salaNome", equalTo("Sala Reserva"));
    }

    @Test
    void rejeitaPeriodoInvalidoComHttp400() {
        given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "capacidadeMinima": 4,
                          "inicioDesejado": "2026-12-15T15:00:00",
                          "fimDesejado": "2026-12-15T14:00:00"
                        }
                        """)
                .when()
                .post("/api/v1/sugestoes")
                .then()
                .statusCode(400);
    }

    @Test
    void aceitaSugestaoCriaReservaEPublicaEvento() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 16, 9, 0);
        LocalDateTime fim = LocalDateTime.of(2026, 12, 16, 10, 0);

        when(reservaSalasClient.criarReserva(any()))
                .thenReturn(new ReservaCriadaDto(77L, 3L, "Sala Ideal", 2L, "Ana", inicio, fim, "ATIVA"));

        given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "salaId": 3,
                          "salaNome": "Sala Ideal",
                          "usuarioId": 2,
                          "inicio": "2026-12-16T09:00:00",
                          "fim": "2026-12-16T10:00:00",
                          "pontuacao": 105.0,
                          "motivo": "Melhor opção",
                          "criarReserva": true
                        }
                        """)
                .when()
                .post("/api/v1/sugestoes/sug-77/aceitar")
                .then()
                .statusCode(201)
                .body("sugestaoId", equalTo("sug-77"))
                .body("reservaId", equalTo(77));

        verify(reservaSalasClient).publicarSugestaoAceita(any(SugestaoAceitaEvent.class));
    }
}
