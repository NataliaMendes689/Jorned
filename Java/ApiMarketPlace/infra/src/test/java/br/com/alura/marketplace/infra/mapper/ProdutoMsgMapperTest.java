package br.com.alura.marketplace.infra.mapper;

import br.com.alura.marketplace.domain.entity.Produto;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static br.com.alura.marketplace.domain.entity.factory.ProdutoFactory.criarProduto;
import static br.com.alura.marketplace.infra.msg.assertions.ProdutoMsgAssertions.afirmaQue_ProdutoMsg;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mapstruct.factory.Mappers.getMapper;

class ProdutoMsgMapperTest {

    private static final ProdutoMsgMapper mapper = getMapper(ProdutoMsgMapper.class);

    private Produto source;

    @BeforeEach
    void setUp() {
        source = criarProduto().comTodosOsCampos();
    }

    @AfterEach
    void tearDown() {
        source = null;
    }

    @DisplayName("Quando converter Produto para ProdutoMsg")
    @Nested
    class Converter {

        @DisplayName("Então deve executar com sucesso")
        @Nested
        class Sucesso {

            @DisplayName("Dado um Produto com todos os campos")
            @Test
            void teste1() {
                // Quando
                var atual = mapper.converter(source);
                // Então
                afirmaQue_ProdutoMsg(atual)
                        .foiConvertidoDe_Produto();
            }

            @DisplayName("Dado um Produto nulo deve retornar nulo")
            @Test
            void teste2() {
                assertThat(mapper.converter(null))
                        .isNull();
            }
        }
    }
}
