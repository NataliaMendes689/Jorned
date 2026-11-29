package br.com.alura.controller;

import br.com.alura.domain.Audit;
import br.com.alura.service.BankingAuditService;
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
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;

@QuarkusTest
class BankingAuditControllerTest {

    @InjectMock
    BankingAuditService service;

    @Test
    void deveCadastrarAuditoriaValidaRetornando201() {
        Audit salvo = new Audit(1L, "12345678000199", "ATIVO");
        Mockito.when(service.cadastrar(Mockito.any(Audit.class)))
                .thenReturn(Uni.createFrom().item(salvo));

        given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "cnpj": "12345678000199",
                          "status": "ATIVO"
                        }
                        """)
                .when()
                .post("/audits")
                .then()
                .statusCode(201)
                .body("cnpj", equalTo("12345678000199"))
                .body("status", equalTo("ATIVO"));
    }

    @Test
    void deveRetornar400QuandoPayloadForInvalido() {
        given()
                .contentType(ContentType.JSON)
                .body("""
                        {
                          "cnpj": "",
                          "status": ""
                        }
                        """)
                .when()
                .post("/audits")
                .then()
                .statusCode(400);
    }

    @Test
    void deveListarEBuscarPorCnpj() {
        Audit registro = new Audit(1L, "12345678000199", "INATIVO");
        Mockito.when(service.listarTodos()).thenReturn(Uni.createFrom().item(List.of(registro)));
        Mockito.when(service.buscarPorCnpj("12345678000199")).thenReturn(Uni.createFrom().item(List.of(registro)));
        Mockito.when(service.buscarPorCnpj("00000000000000")).thenReturn(Uni.createFrom().item(List.of()));

        given()
                .when().get("/audits")
                .then()
                .statusCode(200)
                .body("$", hasSize(1))
                .body("[0].status", equalTo("INATIVO"));

        given()
                .when().get("/audits/12345678000199")
                .then()
                .statusCode(200)
                .body("$", hasSize(1));

        given()
                .when().get("/audits/00000000000000")
                .then()
                .statusCode(204);
    }

    @Test
    void deveTransmitirAuditoriasViaStreamSse() {
        Mockito.when(service.listarComoStream())
                .thenReturn(Multi.createFrom().item(new Audit(1L, "12345678000199", "ATIVO")));

        given()
                .when().get("/audits/stream")
                .then()
                .statusCode(200)
                .body(containsString("12345678000199"));
    }

    @Test
    void deveExporEndpointsDeSaudeMetricasEOpenApi() {
        given().when().get("/q/health/live").then().statusCode(200);
        given().when().get("/metrics").then().statusCode(200);
        given().when().get("/api-docs").then().statusCode(200);
    }

    @Test
    void deveProcessarRequisicoesSimultaneasSemBloqueio() {
        Mockito.when(service.listarTodos())
                .thenAnswer(inv -> Uni.createFrom().item(List.of(new Audit(1L, "12345678000199", "ATIVO"))));

        try (ExecutorService pool = Executors.newFixedThreadPool(10)) {
            List<CompletableFuture<Integer>> chamadas = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                chamadas.add(CompletableFuture.supplyAsync(
                        () -> given().when().get("/audits").statusCode(),
                        pool
                ));
            }
            for (CompletableFuture<Integer> chamada : chamadas) {
                assertEquals(200, chamada.join());
            }
        }
    }
}
