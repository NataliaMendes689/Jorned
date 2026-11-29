package br.com.alurafood.avaliacao.avaliacao.amqp;

import br.com.alurafood.avaliacao.avaliacao.dto.PagamentoDto;
import br.com.alurafood.avaliacao.avaliacao.service.AvaliacaoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AvaliacaoListener {

    private final AvaliacaoService avaliacaoService;

    @RabbitListener(queues = "${alurafood.amqp.queue:pagamentos.detalhes-avaliacao}")
    public void recebeMensagem(@Payload PagamentoDto pagamento) {
        if (pagamento == null || pagamento.getId() == null) {
            throw new IllegalArgumentException("Payload de pagamento invalido recebido na fila de avaliacao");
        }

        log.info(
                "Processando avaliacao para pagamentoId={}, pedidoId={}, status={}",
                pagamento.getId(),
                pagamento.getPedidoId(),
                pagamento.getStatus()
        );

        if ("0000".equals(pagamento.getNumero())) {
            throw new IllegalStateException(
                    "Falha simulada ao processar avaliacao do pagamento " + pagamento.getId()
            );
        }

        avaliacaoService.registrarSolicitacaoAvaliacao(pagamento);
    }
}
