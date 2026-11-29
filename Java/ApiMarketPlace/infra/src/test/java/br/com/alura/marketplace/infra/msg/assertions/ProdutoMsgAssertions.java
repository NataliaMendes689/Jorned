package br.com.alura.marketplace.infra.msg.assertions;

import br.com.alura.marketplace.infra.msg.ProdutoMsg;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;

import static br.com.alura.marketplace.domain.entity.Produto.Status.AVAILABLE;
import static br.com.alura.marketplace.domain.util.DateUtil.newDateTime;
import static br.com.alura.marketplace.domain.util.ReflectionUtil.afirmaQueOObjeto;
import static br.com.alura.marketplace.infra.msg.assertions.FotoMsgAssertions.afirmaQue_FotoMsg;
import static lombok.AccessLevel.PRIVATE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.spy;

@RequiredArgsConstructor(access = PRIVATE)
public final class ProdutoMsgAssertions {

    private final ProdutoMsg atual;

    public static ProdutoMsgAssertions afirmaQue_ProdutoMsg(ProdutoMsg atual) {
        return new ProdutoMsgAssertions(spy(atual));
    }

    /**
     * @see br.com.alura.marketplace.domain.entity.factory.ProdutoFactory
     * .comTodosOsCampos()
     */
    public void foiConvertidoDe_Produto() {
        assertThat(atual.getProdutoId())
                .hasToString("45bd68cf-f261-4187-ad59-8e8f9cce47e6");
        assertThat(atual.getNome())
                .isEqualTo("Produto 1");
        assertThat(atual.getCategoria())
                .isEqualTo("Categoria 1");
        assertThat(atual.getStatus())
                .isEqualTo(AVAILABLE);
        assertThat(atual.getDescricao())
                .isEqualTo("Descrição 1");
        assertThat(atual.getValor())
                .isEqualTo(new BigDecimal("1.99"));
        assertThat(atual.getPetStorePetId())
                .isEqualTo(1L);
        afirmaQue_FotoMsg(atual.getFotos().getFirst())
                .foiConvertidoDe_Foto();
        assertThat(atual.getTags())
                .containsExactly("Tag 1");
        assertThat(atual.getCriadoEm())
                .isEqualTo(newDateTime("21/12/2025 23:59:59"));
        assertThat(atual.getAtualizadoEm())
                .isEqualTo(newDateTime("22/12/2025 23:59:59"));
        // E
        afirmaQueOObjeto(atual)
                .teveTodosOsMetodosGetVerificadosPeloMenosUmaVez();
    }
}
