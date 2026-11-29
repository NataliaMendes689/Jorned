package br.com.alura.marketplace.domain.usecase;

import br.com.alura.marketplace.domain.entity.Produto;
import br.com.alura.marketplace.domain.exception.NotFoundException;
import br.com.alura.marketplace.domain.repository.ProdutoRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static br.com.alura.marketplace.domain.entity.factory.ProdutoFactory.criarProduto;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsultaProdutoUseCaseTest {

    @InjectMocks
    ConsultaProdutoUseCase consultaProdutoUseCase;

    @Mock
    ProdutoRepository produtoRepository;

    private UUID produtoId;

    @BeforeEach
    void setUp() {
        produtoId = UUID.fromString("45bd68cf-f261-4187-ad59-8e8f9cce47e6");
    }

    @AfterEach
    void tearDown() {
        reset(produtoRepository);
    }

    @DisplayName("Quando consultar um produto por id")
    @Nested
    class Consultar {

        @DisplayName("Então deve executar com sucesso")
        @Nested
        class Sucesso {

            @DisplayName("Dado um id existente na base")
            @Test
            void teste1() {
                // Dado
                var esperado = criarProduto().comTodosOsCampos();
                when(produtoRepository.findById(produtoId))
                        .thenReturn(Optional.of(esperado));

                // Quando
                var atual = consultaProdutoUseCase.consultarPorId(produtoId);

                // Então
                assertThat(atual).isEqualTo(esperado);
                assertThat(atual.getProdutoId()).isEqualTo(produtoId);
                assertThat(atual.getNome()).isEqualTo("Produto 1");
                verify(produtoRepository).findById(produtoId);
            }

            @DisplayName("Dado injeção manual de dependência via construtor")
            @Test
            void teste2() {
                // Dado
                var esperado = criarProduto().comTodosOsCampos();
                when(produtoRepository.findById(produtoId))
                        .thenReturn(Optional.of(esperado));
                var useCaseManual = new ConsultaProdutoUseCase(produtoRepository);

                // Quando
                var atual = useCaseManual.consultarPorId(produtoId);

                // Então
                assertThat(atual).isEqualTo(esperado);
                verify(produtoRepository).findById(produtoId);
            }
        }

        @DisplayName("Então deve retornar erro")
        @Nested
        class Erro {

            @DisplayName("Dado um id inexistente na base")
            @Test
            void teste1() {
                // Dado
                when(produtoRepository.findById(produtoId))
                        .thenReturn(Optional.empty());

                // Quando / Então
                var exception = assertThrows(NotFoundException.class,
                        () -> consultaProdutoUseCase.consultarPorId(produtoId));
                assertThat(exception.getMessage()).contains("Produto");
                verify(produtoRepository).findById(produtoId);
            }
        }
    }
}
