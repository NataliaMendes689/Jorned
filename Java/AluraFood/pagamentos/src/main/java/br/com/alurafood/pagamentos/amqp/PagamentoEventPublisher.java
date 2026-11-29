package br.com.alurafood.pagamentos.amqp;

import br.com.alurafood.pagamentos.dto.PagamentoDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.UUID;

@Slf4j
@Component
public class PagamentoEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final String exchangeName;

    public PagamentoEventPublisher(
            RabbitTemplate rabbitTemplate,
            @Value("${alurafood.amqp.exchange:pagamentos.ex}") String exchangeName
    ) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchangeName = exchangeName;
    }

    public void publicarPagamento(PagamentoDto pagamento) {
        Objects.requireNonNull(pagamento, "pagamento must not be null");
        PagamentoEventoDto evento = PagamentoEventoDto.from(pagamento);
        String messageId = UUID.randomUUID().toString();
        String correlationId = "pagamento-" + evento.getId();

        MessagePostProcessor metadataProcessor = message -> {
            message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
            message.getMessageProperties().setMessageId(messageId);
            message.getMessageProperties().setCorrelationId(correlationId);
            return message;
        };

        rabbitTemplate.convertAndSend(exchangeName, "", evento, metadataProcessor);
        log.info(
                "Evento de pagamento publicado: pagamentoId={}, pedidoId={}, status={}, exchange={}, messageId={}",
                evento.getId(),
                evento.getPedidoId(),
                evento.getStatus(),
                exchangeName,
                messageId
        );
    }
}
