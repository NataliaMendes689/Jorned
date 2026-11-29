package br.com.alurafood.avaliacao.avaliacao;

import br.com.alurafood.avaliacao.avaliacao.amqp.AvaliacaoAMQPConfiguration;
import br.com.alurafood.avaliacao.avaliacao.amqp.AvaliacaoListener;
import br.com.alurafood.avaliacao.avaliacao.controller.AvaliacaoController;
import br.com.alurafood.avaliacao.avaliacao.dto.AvaliacaoRegistroDto;
import br.com.alurafood.avaliacao.avaliacao.dto.PagamentoDto;
import br.com.alurafood.avaliacao.avaliacao.dto.StatusPagamento;
import br.com.alurafood.avaliacao.avaliacao.service.AvaliacaoService;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AvaliacaoAmqpTest {

    @Test
    void deveConfigurarTopologiaDuravelComDirectDlxEDlq() {
        AvaliacaoAMQPConfiguration config = new AvaliacaoAMQPConfiguration();
        ReflectionTestUtils.setField(config, "exchangeName", "pagamentos.ex");
        ReflectionTestUtils.setField(config, "dlxName", "pagamentos.dlx");
        ReflectionTestUtils.setField(config, "queueName", "pagamentos.detalhes-avaliacao");
        ReflectionTestUtils.setField(config, "dlqName", "pagamentos.detalhes-avaliacao-dlq");

        Queue principal = config.filaDetalhesAvaliacao();
        Queue dlq = config.filaDlqDetalhesAvaliacao();
        FanoutExchange fanout = config.fanoutExchange();
        DirectExchange dlx = config.deadLetterExchange();
        Binding dlqBinding = config.bindDlxPagamentoPedido();

        assertThat(principal.getName()).isEqualTo("pagamentos.detalhes-avaliacao");
        assertThat(principal.isDurable()).isTrue();
        assertThat(principal.getArguments())
                .containsEntry("x-dead-letter-exchange", "pagamentos.dlx")
                .containsEntry("x-dead-letter-routing-key", "pagamentos.detalhes-avaliacao-dlq");

        assertThat(dlq.getName()).isEqualTo("pagamentos.detalhes-avaliacao-dlq");
        assertThat(dlq.isDurable()).isTrue();
        assertThat(fanout.isDurable()).isTrue();
        assertThat(dlx.isDurable()).isTrue();
        assertThat(dlqBinding.getRoutingKey()).isEqualTo("pagamentos.detalhes-avaliacao-dlq");
    }

    @Test
    void deveRegistrarAvaliacaoDeFormaIdempotenteEExporViaController() {
        AvaliacaoService service = new AvaliacaoService();
        AvaliacaoListener listener = new AvaliacaoListener(service);
        AvaliacaoController controller = new AvaliacaoController(service);

        PagamentoDto pagamento = new PagamentoDto();
        pagamento.setId(55L);
        pagamento.setPedidoId(12L);
        pagamento.setNome("Ana");
        pagamento.setNumero(null);
        pagamento.setValor(new BigDecimal("89.90"));
        pagamento.setStatus(StatusPagamento.CONFIRMADO);

        listener.recebeMensagem(pagamento);
        listener.recebeMensagem(pagamento);

        assertThat(controller.listar()).hasSize(1);
        ResponseEntity<AvaliacaoRegistroDto> encontrado = controller.buscarPorPagamento(55L);
        assertThat(encontrado.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(encontrado.getBody()).isNotNull();
        assertThat(encontrado.getBody().pedidoId()).isEqualTo(12L);
        assertThat(controller.buscarPorPagamento(999L).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void deveRejeitarNumero0000ParaAcionarRetryEDlq() {
        AvaliacaoService service = new AvaliacaoService();
        AvaliacaoListener listener = new AvaliacaoListener(service);

        PagamentoDto falhaSimulada = new PagamentoDto();
        falhaSimulada.setId(88L);
        falhaSimulada.setPedidoId(15L);
        falhaSimulada.setNumero("0000");

        assertThatThrownBy(() -> listener.recebeMensagem(falhaSimulada))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("88");
        assertThat(service.listarTodas()).isEmpty();
    }
}
