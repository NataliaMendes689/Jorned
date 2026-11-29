package br.com.alurafood.pedidos;

import br.com.alurafood.pedidos.amqp.PagamentoListener;
import br.com.alurafood.pedidos.amqp.PedidoAMQPConfiguration;
import br.com.alurafood.pedidos.dto.PagamentoDto;
import br.com.alurafood.pedidos.dto.StatusPagamento;
import br.com.alurafood.pedidos.model.Pedido;
import br.com.alurafood.pedidos.model.Status;
import br.com.alurafood.pedidos.repository.PedidoRepository;
import br.com.alurafood.pedidos.service.PedidoService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PedidoAmqpTest {

    @Mock
    private PedidoRepository pedidoRepository;

    @Test
    void deveConfigurarTopologiaAmqpDuravelComDirectDlxEDlq() {
        PedidoAMQPConfiguration config = new PedidoAMQPConfiguration();
        ReflectionTestUtils.setField(config, "exchangeName", "pagamentos.ex");
        ReflectionTestUtils.setField(config, "dlxName", "pagamentos.dlx");
        ReflectionTestUtils.setField(config, "queueName", "pagamentos.detalhes-pedido");
        ReflectionTestUtils.setField(config, "dlqName", "pagamentos.detalhes-pedido-dlq");

        Queue principal = config.filaDetalhesPedido();
        Queue dlq = config.filaDlqDetalhesPedido();
        FanoutExchange fanout = config.fanoutExchange();
        DirectExchange dlx = config.deadLetterExchange();
        Binding dlqBinding = config.bindDlxPagamentoPedido();

        assertThat(principal.getName()).isEqualTo("pagamentos.detalhes-pedido");
        assertThat(principal.isDurable()).isTrue();
        assertThat(principal.getArguments())
                .containsEntry("x-dead-letter-exchange", "pagamentos.dlx")
                .containsEntry("x-dead-letter-routing-key", "pagamentos.detalhes-pedido-dlq");

        assertThat(dlq.getName()).isEqualTo("pagamentos.detalhes-pedido-dlq");
        assertThat(dlq.isDurable()).isTrue();
        assertThat(fanout.isDurable()).isTrue();
        assertThat(dlx.isDurable()).isTrue();
        assertThat(dlqBinding.getRoutingKey()).isEqualTo("pagamentos.detalhes-pedido-dlq");
    }

    @Test
    void deveAprovarPedidoQuandoPagamentoConfirmadoEIgnorarDuplicidade() {
        PedidoService service = new PedidoService(new ModelMapper());
        ReflectionTestUtils.setField(service, "repository", pedidoRepository);
        PagamentoListener listener = new PagamentoListener(service);

        Pedido pendente = new Pedido();
        pendente.setId(99L);
        pendente.setStatus(Status.REALIZADO);

        Pedido jaPago = new Pedido();
        jaPago.setId(99L);
        jaPago.setStatus(Status.PAGO);

        when(pedidoRepository.porIdComItens(99L)).thenReturn(pendente, jaPago);

        PagamentoDto confirmadoSemIntegracao = new PagamentoDto();
        confirmadoSemIntegracao.setId(10L);
        confirmadoSemIntegracao.setPedidoId(99L);
        confirmadoSemIntegracao.setValor(new BigDecimal("49.90"));
        confirmadoSemIntegracao.setStatus(StatusPagamento.CONFIRMADO_SEM_INTEGRACAO);

        listener.recebeMensagem(confirmadoSemIntegracao);
        verify(pedidoRepository).atualizaStatus(Status.PAGO, pendente);

        listener.recebeMensagem(confirmadoSemIntegracao);
        verify(pedidoRepository, never()).atualizaStatus(Status.PAGO, jaPago);
    }

    @Test
    void naoDeveAprovarPedidoQuandoStatusAindaCriadoERejeitaPayloadInvalido() {
        PedidoService service = new PedidoService(new ModelMapper());
        ReflectionTestUtils.setField(service, "repository", pedidoRepository);
        PagamentoListener listener = new PagamentoListener(service);

        PagamentoDto criado = new PagamentoDto();
        criado.setId(1L);
        criado.setPedidoId(20L);
        criado.setStatus(StatusPagamento.CRIADO);

        listener.recebeMensagem(criado);
        verifyNoInteractions(pedidoRepository);

        PagamentoDto invalido = new PagamentoDto();
        invalido.setId(1L);
        assertThatThrownBy(() -> listener.recebeMensagem(invalido))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
