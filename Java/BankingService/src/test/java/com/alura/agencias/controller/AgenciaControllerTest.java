package com.alura.agencias.controller;

import com.alura.agencias.domain.Agencia;
import com.alura.agencias.domain.Endereco;
import com.alura.agencias.exception.AgenciaNaoAtivaOuNaoEncontradaException;
import com.alura.agencias.service.AgenciaService;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.blankOrNullString;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;

@QuarkusTest
class AgenciaControllerTest {

    @InjectMock
    AgenciaService agenciaService;

    @Test
    void deveCadastrarAgenciaValidaRetornando201() {
        Mockito.when(agenciaService.cadastrar(Mockito.any(Agencia.class)))
                .thenReturn(Uni.createFrom().voidItem());

        given()
                .contentType(ContentType.JSON)
                .body(payloadValido())
                .when()
                .post("/agencias")
                .then()
                .statusCode(201);
    }

    @Test
    void deveRetornar400QuandoPayloadForInvalido() {
        String payloadInvalido = """
                {
                  "nome": "",
                  "razaoSocial": "Banco Teste S/A",
                  "cnpj": "",
                  "endereco": {
                    "rua": "Av Paulista",
                    "logradouro": "Bela Vista",
                    "complemento": "Conj 1",
                    "numero": 100
                  }
                }
                """;

        given()
                .contentType(ContentType.JSON)
                .body(payloadInvalido)
                .when()
                .post("/agencias")
                .then()
                .statusCode(400);
    }

    @Test
    void deveRetornar422QuandoAgenciaNaoEstiverAtivaOuNaoForEncontrada() {
        Mockito.when(agenciaService.cadastrar(Mockito.any(Agencia.class)))
                .thenReturn(Uni.createFrom().failure(new AgenciaNaoAtivaOuNaoEncontradaException()));

        given()
                .contentType(ContentType.JSON)
                .body(payloadValido())
                .when()
                .post("/agencias")
                .then()
                .statusCode(422)
                .body("status", equalTo(422));
    }

    @Test
    void deveListarBuscarAtualizarEDeletarAgencias() {
        Agencia agencia = criarAgencia();
        Mockito.when(agenciaService.listarTodas()).thenReturn(Uni.createFrom().item(List.of(agencia)));
        Mockito.when(agenciaService.buscarPorId(1L)).thenReturn(Uni.createFrom().item(agencia));
        Mockito.when(agenciaService.buscarPorId(999L)).thenReturn(Uni.createFrom().nullItem());
        Mockito.when(agenciaService.alterar(Mockito.any(Agencia.class)))
                .thenReturn(Uni.createFrom().item(1))
                .thenReturn(Uni.createFrom().item(0));
        Mockito.when(agenciaService.deletar(1L)).thenReturn(Uni.createFrom().item(true));
        Mockito.when(agenciaService.deletar(999L)).thenReturn(Uni.createFrom().item(false));

        given()
                .when().get("/agencias")
                .then()
                .statusCode(200)
                .body("$", hasSize(1))
                .body("[0].cnpj", equalTo("12345678000199"));

        given()
                .when().get("/agencias/1")
                .then()
                .statusCode(200)
                .body("nome", equalTo("Agencia Centro"));

        given()
                .when().get("/agencias/999")
                .then()
                .statusCode(404);

        given()
                .contentType(ContentType.JSON)
                .body(payloadValido())
                .when().put("/agencias")
                .then()
                .statusCode(200);

        given()
                .contentType(ContentType.JSON)
                .body(payloadValido())
                .when().put("/agencias")
                .then()
                .statusCode(404);

        given()
                .when().delete("/agencias/1")
                .then()
                .statusCode(204);

        given()
                .when().delete("/agencias/999")
                .then()
                .statusCode(404);
    }

    @Test
    void deveTransmitirAgenciasViaStreamSse() {
        Mockito.when(agenciaService.listarComoStream())
                .thenReturn(Multi.createFrom().item(criarAgencia()));

        given()
                .when().get("/agencias/stream")
                .then()
                .statusCode(200)
                .body(containsString("12345678000199"));
    }

    @Test
    void deveProcessarRequisicoesSimultaneasSemBloqueio() {
        Mockito.when(agenciaService.listarTodas())
                .thenAnswer(inv -> Uni.createFrom().item(List.of(criarAgencia())));

        try (ExecutorService pool = Executors.newFixedThreadPool(10)) {
            List<CompletableFuture<Integer>> chamadas = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                chamadas.add(CompletableFuture.supplyAsync(
                        () -> given().when().get("/agencias").statusCode(),
                        pool
                ));
            }
            for (CompletableFuture<Integer> chamada : chamadas) {
                assertEquals(200, chamada.join());
            }
        }
    }

    @Test
    void devePropagarOuGerarCorrelationIdHeader() {
        Mockito.when(agenciaService.listarTodas()).thenReturn(Uni.createFrom().item(List.of()));

        given()
                .header("X-Correlation-Id", "req-trace-123")
                .when().get("/agencias")
                .then()
                .statusCode(200)
                .header("X-Correlation-Id", equalTo("req-trace-123"));

        given()
                .when().get("/agencias")
                .then()
                .statusCode(200)
                .header("X-Correlation-Id", not(blankOrNullString()));
    }

    @Test
    void deveExporEndpointsDeObservabilidadeEOpenApi() {
        given().when().get("/q/health/live").then().statusCode(200);
        given().when().get("/api-docs").then().statusCode(200);
        given().when().get("/metrics").then().statusCode(200);
    }

    private String payloadValido() {
        return """
                {
                  "id": 1,
                  "nome": "Agencia Centro",
                  "razaoSocial": "Banco Teste S/A",
                  "cnpj": "12345678000199",
                  "endereco": {
                    "id": 1,
                    "rua": "Av Paulista",
                    "logradouro": "Bela Vista",
                    "complemento": "Conj 1",
                    "numero": 100
                  }
                }
                """;
    }

    private Agencia criarAgencia() {
        return new Agencia(
                1L,
                "Agencia Centro",
                "Banco Teste S/A",
                "12345678000199",
                new Endereco(1L, "Av Paulista", "Bela Vista", "Conj 1", 100)
        );
    }
}
