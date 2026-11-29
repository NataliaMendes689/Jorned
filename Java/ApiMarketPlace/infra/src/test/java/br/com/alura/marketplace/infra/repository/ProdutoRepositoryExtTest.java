package br.com.alura.marketplace.infra.repository;

import br.com.alura.marketplace.domain.entity.Produto;
import br.com.alura.marketplace.domain.repository.ProdutoRepository;
import br.com.alura.marketplace.infra.config.JpaConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

import static br.com.alura.marketplace.domain.entity.Produto.Status.SOLD;
import static br.com.alura.marketplace.domain.entity.factory.ProdutoFactory.criarProduto;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.util.ReflectionTestUtils.setField;

@ActiveProfiles("test")
@DataJpaTest
@ContextConfiguration(classes = JpaConfig.class)
class ProdutoRepositoryExtTest {

    @Autowired
    TestEntityManager em;

    @Autowired
    ProdutoRepository produtoRepository;

    @DisplayName("Quando salvar produto")
    @Nested
    class Save {

        @DisplayName("Entao deve executar com sucesso")
        @Nested
        class Success {

            @DisplayName("Dado um produto com todos os campos")
            @Test
            void test1() {
                // Given
                var produto = criarProduto()
                        .comTodosOsCamposExcetoDB();
                // When
                var actual = produtoRepository.save(produto);
                em.flush();
                em.clear();
                var persisted = em.find(Produto.class, actual.getProdutoId());
                // Then
                assertThat(actual.getProdutoId()).isNotNull();
                assertThat(persisted).isNotNull();
                assertThat(persisted.getNome()).isEqualTo("Produto 1");
                assertThat(persisted.getCriadoEm()).isNotNull();
            }
        }
    }

    @DisplayName("Quando consultar produto por nome")
    @Nested
    class FindByNome {

        @DisplayName("Então deve retornar o produto encontrado")
        @Nested
        class Success {

            @DisplayName("Dado um nome existente na base")
            @Test
            void test1() {
                // Given
                var persisted = em.persistAndFlush(criarProduto().comTodosOsCamposExcetoDB());
                em.clear();

                // When
                var actual = produtoRepository.findByNome("Produto 1");

                // Then
                assertThat(actual).isPresent();
                assertThat(actual.get().getProdutoId()).isEqualTo(persisted.getProdutoId());
                assertThat(actual.get().getNome()).isEqualTo("Produto 1");
            }
        }

        @DisplayName("Então deve retornar vazio")
        @Nested
        class NotFound {

            @DisplayName("Dado um nome inexistente na base")
            @Test
            void test1() {
                // When
                var actual = produtoRepository.findByNome("Produto Inexistente");

                // Then
                assertThat(actual).isEmpty();
            }
        }
    }

    @DisplayName("Quando consultar produtos por status")
    @Nested
    class FindByStatus {

        @DisplayName("Então deve retornar apenas produtos com o status filtrado")
        @Test
        void test1() {
            // Given
            em.persistAndFlush(criarProduto().comTodosOsCamposExcetoDB());

            var vendido = criarProduto().comTodosOsCamposExcetoDB();
            setField(vendido, "nome", "Produto Vendido");
            setField(vendido, "status", SOLD);
            em.persistAndFlush(vendido);
            em.clear();

            // When
            var actual = produtoRepository.findByStatus(SOLD);

            // Then
            assertThat(actual)
                    .hasSize(1)
                    .extracting(Produto::getNome)
                    .containsExactly("Produto Vendido");
        }
    }
}
