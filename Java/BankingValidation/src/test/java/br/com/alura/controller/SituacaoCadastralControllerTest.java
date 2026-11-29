package br.com.alura.controller;

import br.com.alura.domain.Agencia;
import br.com.alura.service.SituacaoCadastralService;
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
class SituacaoCadastralControllerTest {

    @InjectMock
    SituacaoCadastralService service;

    @Test
    void deveCadastrarEValidarSituacaoCadastral() {
        Mockito.when(service.cadastrar(Mockito.any(Agencia.class)))
                .thenReturn(Uni.createFrom().voidItem());

        given()
                .contentType(ContentType.JSON)
                .body(payloadValido())
                .when().post("/situacao-cadastral")
                .then().statusCode(201);

        String payloadInvalido = """
                {
                  "nome": "",
                  "razaoSocial": "Banco Teste S/A",
                  "cnpj": "",
                  "situacaoCadastral": ""
                }
                """;

        given()
                .contentType(ContentType.JSON)
                .body(payloadInvalido)
                .when().post("/situacao-cadastral")
                .then().statusCode(400);
    }

    @Test
    void deveListarBuscarPorCnpjAtualizarETransmitirStream() {
        Agencia agencia = criarAgencia();
        Mockito.when(service.buscarTodos()).thenReturn(Uni.createFrom().item(List.of(agencia)));
        Mockito.when(service.buscarTodosStream()).thenReturn(Multi.createFrom().item(agencia));
        Mockito.when(service.buscarPorCnpj("15130254000100")).thenReturn(Uni.createFrom().item(agencia));
        Mockito.when(service.buscarPorCnpj("00000000000000")).thenReturn(Uni.createFrom().nullItem());
        Mockito.when(service.alterar(Mockito.any(Agencia.class)))
                .thenReturn(Uni.createFrom().item(1))
                .thenReturn(Uni.createFrom().item(0));

        given()
                .when().get("/situacao-cadastral")
                .then()
                .statusCode(200)
                .body("$", hasSize(1))
                .body("[0].cnpj", equalTo("15130254000100"));

        given()
                .when().get("/situacao-cadastral/stream")
                .then()
                .statusCode(200)
                .body(containsString("15130254000100"));

        given()
                .when().get("/situacao-cadastral/15130254000100")
                .then()
                .statusCode(200)
                .body("situacaoCadastral", equalTo("ATIVO"));

        given()
                .when().get("/situacao-cadastral/00000000000000")
                .then()
                .statusCode(204);

        given()
                .contentType(ContentType.JSON)
                .body(payloadValido())
                .when().put("/situacao-cadastral")
                .then()
                .statusCode(200);

        given()
                .contentType(ContentType.JSON)
                .body(payloadValido())
                .when().put("/situacao-cadastral")
                .then()
                .statusCode(404);
    }

    @Test
    void deveProcessarRequisicoesSimultaneasSemBloqueio() {
        Mockito.when(service.buscarTodos())
                .thenAnswer(inv -> Uni.createFrom().item(List.of(criarAgencia())));

        try (ExecutorService pool = Executors.newFixedThreadPool(10)) {
            List<CompletableFuture<Integer>> chamadas = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                chamadas.add(CompletableFuture.supplyAsync(
                        () -> given().when().get("/situacao-cadastral").statusCode(),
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
        Mockito.when(service.buscarTodos()).thenReturn(Uni.createFrom().item(List.of()));

        given()
                .header("X-Correlation-Id", "val-trace-456")
                .when().get("/situacao-cadastral")
                .then()
                .statusCode(200)
                .header("X-Correlation-Id", equalTo("val-trace-456"));

        given()
                .when().get("/situacao-cadastral")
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
                  "nome": "Agencia BSB",
                  "razaoSocial": "Asa Norte AGENCIA BSB",
                  "cnpj": "15130254000100",
                  "situacaoCadastral": "ATIVO"
                }
                """;
    }

    private Agencia criarAgencia() {
        return new Agencia(1L, "Agencia BSB", "Asa Norte AGENCIA BSB", "15130254000100", "ATIVO");
    }
}
