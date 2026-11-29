package br.com.alura.codechella;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.FluxExchangeResult;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class IngressoControllerTests {

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private VendaRepository vendaRepository;

    @Test
    void comprarIngressoAtualizaEstoqueERegistraVenda() {
        CompraDto compra = new CompraDto(1L, 4);

        webTestClient.post()
                .uri("/ingressos/compra")
                .bodyValue(compra)
                .exchange()
                .expectStatus().isOk()
                .expectBody(IngressoDto.class)
                .value(response -> {
                    assertEquals(1L, response.id());
                    assertEquals(450, response.total());
                });

        webTestClient.get()
                .uri("/ingressos/1")
                .exchange()
                .expectStatus().isOk()
                .expectBody(IngressoDto.class)
                .value(atualizado -> assertEquals(450, atualizado.total()));

        StepVerifier.create(vendaRepository.findByIngressoId(1L))
                .assertNext(venda -> {
                    assertEquals(1L, venda.getIngressoId());
                    assertEquals(4, venda.getTotal());
                })
                .verifyComplete();
    }

    @Test
    void comprarIngressoSemEstoqueDisponivelRetorna400() {
        CompraDto compraExcedente = new CompraDto(10L, 50);

        webTestClient.post()
                .uri("/ingressos/compra")
                .bodyValue(compraExcedente)
                .exchange()
                .expectStatus().isBadRequest();

        webTestClient.get()
                .uri("/ingressos/10")
                .exchange()
                .expectStatus().isOk()
                .expectBody(IngressoDto.class)
                .value(ingresso -> assertEquals(9, ingresso.total()));
    }

    @Test
    void acompanharIngressosDisponiveisViaSse() {
        FluxExchangeResult<IngressoDto> result = webTestClient.get()
                .uri("/ingressos/2/disponivel")
                .accept(MediaType.TEXT_EVENT_STREAM)
                .exchange()
                .expectStatus().isOk()
                .returnResult(IngressoDto.class);

        StepVerifier.create(result.getResponseBody().take(1))
                .assertNext(ingresso -> {
                    assertEquals(2L, ingresso.id());
                    assertEquals(TipoIngresso.PISTA_PREMIUM, ingresso.tipo());
                })
                .verifyComplete();
    }

    @Test
    void cicloCompletoCrudIngresso() {
        IngressoDto novoIngresso = new IngressoDto(null, 1L, TipoIngresso.CAMAROTE, 499.90, 30);

        IngressoDto criado = webTestClient.post()
                .uri("/ingressos")
                .bodyValue(novoIngresso)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(IngressoDto.class)
                .returnResult()
                .getResponseBody();

        assertNotNull(criado);
        assertNotNull(criado.id());

        IngressoDto atualizado = new IngressoDto(criado.id(), 1L, TipoIngresso.CAMAROTE, 549.90, 25);

        webTestClient.put()
                .uri("/ingressos/" + criado.id())
                .bodyValue(atualizado)
                .exchange()
                .expectStatus().isOk()
                .expectBody(IngressoDto.class)
                .value(response -> {
                    assertEquals(549.90, response.valor());
                    assertEquals(25, response.total());
                });

        webTestClient.delete()
                .uri("/ingressos/" + criado.id())
                .exchange()
                .expectStatus().isNoContent();

        webTestClient.get()
                .uri("/ingressos/" + criado.id())
                .exchange()
                .expectStatus().isNotFound();
    }
}
