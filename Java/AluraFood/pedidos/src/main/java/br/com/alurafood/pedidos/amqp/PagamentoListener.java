package br.com.alurafood.pedidos.amqp;

import br.com.alurafood.pedidos.dto.PagamentoDto;
import br.com.alurafood.pedidos.dto.StatusPagamento;
import br.com.alurafood.pedidos.service.PedidoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PagamentoListener {

    private final PedidoService pedidoService;

    @RabbitListener(queues = "${alurafood.amqp.queue:pagamentos.detalhes-pedido}")
    public void recebeMensagem(@Payload PagamentoDto pagamento) {
        if (pagamento == null || pagamento.getId() == null || pagamento.getPedidoId() == null) {
            throw new IllegalArgumentException("Payload de pagamento invalido recebido na fila de pedidos");
        }

        log.info(
                "Pagamento recebido no servico de pedidos: pagamentoId={}, pedidoId={}, valor={}, status={}",
                pagamento.getId(),
                pagamento.getPedidoId(),
                pagamento.getValor(),
                pagamento.getStatus()
        );

        if (pagamento.getStatus() == StatusPagamento.CONFIRMADO
                || pagamento.getStatus() == StatusPagamento.CONFIRMADO_SEM_INTEGRACAO) {
            pedidoService.aprovaPagamentoPedidoSePendente(pagamento.getPedidoId());
        }
    }
}
