package br.com.alura.marketplace.application.v1.controller;

import br.com.alura.marketplace.application.v1.config.RestControllerTestConfig;
import br.com.alura.marketplace.domain.entity.Produto;
import br.com.alura.marketplace.domain.exception.BusinessException;
import br.com.alura.marketplace.domain.exception.NotFoundException;
import br.com.alura.marketplace.domain.usecase.CadastroProdutoUseCase;
import br.com.alura.marketplace.domain.usecase.ConsultaProdutoUseCase;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static br.com.alura.marketplace.application.v1.dto.ProdutoDtoFactory.criarProdutoDtoRequest;
import static br.com.alura.marketplace.domain.entity.factory.ProdutoFactory.criarProduto;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.util.ReflectionTestUtils.setField;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ActiveProfiles("test")
@SpringBootTest(classes = ProdutoController.class)
@AutoConfigureMockMvc
@ContextConfiguration(classes = RestControllerTestConfig.class)
class ProdutoControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    CadastroProdutoUseCase cadastroProdutoUseCase;

    @MockitoBean
    ConsultaProdutoUseCase consultaProdutoUseCase;

    @Autowired
    ObjectMapper objectMapper;

    @AfterEach
    void tearDown() {
        reset(cadastroProdutoUseCase, consultaProdutoUseCase);
    }

    @DisplayName("Quando consumir POST /v1/produtos")
    @Nested
    class CadastrarProduto {

        @DisplayName("Então deve executar com sucesso")
        @Nested
        class Sucesso {

            @BeforeEach
            void beforeEach() {
                when(cadastroProdutoUseCase.cadastrar(any()))
                        .thenAnswer(invocationOnMock -> {
                            var produto = invocationOnMock.getArgument(0);
                            setField(produto, "produtoId", UUID.fromString("c06de587-4b79-49e7-8c02-aa0aecfec574"));
                            return produto;
                        });
            }

            @DisplayName("Dado um produto com todos os campos")
            @Test
            void teste1() throws Exception {
                // Dado
                var produto = criarProdutoDtoRequest()
                        .comTodosOsCampos();
                // Quando
                mockMvc.perform(post("/v1/produtos")
                                .contentType(APPLICATION_JSON)
                                .accept(APPLICATION_JSON)
                                .characterEncoding(UTF_8.name())
                                .content(objectMapper.writeValueAsString(produto)))
                        // Então
                        .andDo(print())
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.produtoId", is("c06de587-4b79-49e7-8c02-aa0aecfec574")));
            }
        }

        @DisplayName("Então retornar erro")
        @Nested
        class Falha {

            @DisplayName("Dado um produto com valor a menos que 1.99")
            @Test
            void teste1() throws Exception {
                // Dado
                var produto = criarProdutoDtoRequest()
                        .comTodosOsCampos();
                setField(produto, "valor", new BigDecimal("1.98"));
                // Quando
                mockMvc.perform(post("/v1/produtos")
                                .contentType(APPLICATION_JSON)
                                .accept(APPLICATION_JSON)
                                .characterEncoding(UTF_8.name())
                                .content(objectMapper.writeValueAsString(produto)))
                        // Então
                        .andDo(print())
                        .andExpect(status().isBadRequest())
                        .andExpect(content().string("[valor] deve ser maior ou igual a R$ 1,99"));
            }

            @DisplayName("Dado erro de regra de negócio ao cadastrar produto")
            @Test
            void teste2() throws Exception {
                // Dado
                var produto = criarProdutoDtoRequest().comTodosOsCampos();
                when(cadastroProdutoUseCase.cadastrar(any()))
                        .thenThrow(new BusinessException("Regra de negócio violada"));
                // Quando
                mockMvc.perform(post("/v1/produtos")
                                .contentType(APPLICATION_JSON)
                                .accept(APPLICATION_JSON)
                                .characterEncoding(UTF_8.name())
                                .content(objectMapper.writeValueAsString(produto)))
                        // Então
                        .andDo(print())
                        .andExpect(status().isUnprocessableEntity())
                        .andExpect(content().string("Regra de negócio violada"));
            }
        }
    }

    @DisplayName("Quando consumir GET /v1/produtos/{produtoId}")
    @Nested
    class ConsultarProduto {

        @DisplayName("Então deve executar com sucesso")
        @Nested
        class Sucesso {

            @DisplayName("Dado um id existente")
            @Test
            void teste1() throws Exception {
                // Dado
                var produto = criarProduto().comTodosOsCampos();
                var id = produto.getProdutoId();
                when(consultaProdutoUseCase.consultarPorId(id)).thenReturn(produto);

                // Quando
                mockMvc.perform(get("/v1/produtos/{produtoId}", id)
                                .accept(APPLICATION_JSON))
                        // Então
                        .andDo(print())
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.produtoId", is(id.toString())))
                        .andExpect(jsonPath("$.nome", is("Produto 1")))
                        .andExpect(jsonPath("$.categoria", is("Categoria 1")))
                        .andExpect(jsonPath("$.status", is("AVAILABLE")))
                        .andExpect(jsonPath("$.valor", is(1.99)));
            }
        }

        @DisplayName("Então retornar erro")
        @Nested
        class Falha {

            @DisplayName("Dado um id inexistente")
            @Test
            void teste1() throws Exception {
                // Dado
                var id = UUID.fromString("45bd68cf-f261-4187-ad59-8e8f9cce47e6");
                when(consultaProdutoUseCase.consultarPorId(id))
                        .thenThrow(new NotFoundException(Produto.class));

                // Quando
                mockMvc.perform(get("/v1/produtos/{produtoId}", id)
                                .accept(APPLICATION_JSON))
                        // Então
                        .andDo(print())
                        .andExpect(status().isNotFound())
                        .andExpect(content().string("Recurso Produto não econtrado"));
            }

            @DisplayName("Dado um id com formato UUID inválido")
            @Test
            void teste2() throws Exception {
                mockMvc.perform(get("/v1/produtos/{produtoId}", "uuid-invalido")
                                .accept(APPLICATION_JSON))
                        .andDo(print())
                        .andExpect(status().isBadRequest());
            }
        }
    }
}
