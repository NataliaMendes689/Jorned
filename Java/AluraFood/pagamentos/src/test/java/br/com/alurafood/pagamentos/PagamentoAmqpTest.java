package br.com.alurafood.pagamentos;

import br.com.alurafood.pagamentos.amqp.PagamentoAMQPConfiguration;
import br.com.alurafood.pagamentos.amqp.PagamentoEventPublisher;
import br.com.alurafood.pagamentos.amqp.PagamentoEventoDto;
import br.com.alurafood.pagamentos.dto.PagamentoDto;
import br.com.alurafood.pagamentos.http.PedidoClient;
import br.com.alurafood.pagamentos.model.Pagamento;
import br.com.alurafood.pagamentos.model.Status;
import br.com.alurafood.pagamentos.repository.PagamentoRepositoy;
import br.com.alurafood.pagamentos.service.PagamentoService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PagamentoAmqpTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    @Mock
    private PagamentoRepositoy repository;

    @Mock
    private PedidoClient pedidoClient;

    @Mock
    private PagamentoEventPublisher eventPublisher;

    @Spy
    private ModelMapper modelMapper = new ModelMapper();

    @InjectMocks
    private PagamentoService pagamentoService;

    @Test
    void deveConfigurarFanoutExchangeDuravel() {
        PagamentoAMQPConfiguration config = new PagamentoAMQPConfiguration();
        ReflectionTestUtils.setField(config, "exchangeName", "pagamentos.ex");

        FanoutExchange exchange = config.fanoutExchange();

        assertThat(exchange.getName()).isEqualTo("pagamentos.ex");
        assertThat(exchange.isDurable()).isTrue();
    }

    @Test
    void devePublicarEventoPersistenteSemExporCvv() throws Exception {
        PagamentoEventPublisher publisher = new PagamentoEventPublisher(rabbitTemplate, "pagamentos.ex");
        PagamentoDto dto = new PagamentoDto();
        dto.setId(42L);
        dto.setPedidoId(77L);
        dto.setNome("Maria Silva");
        dto.setNumero("1234567890123456");
        dto.setExpiracao("12/29");
        dto.setCodigo("999");
        dto.setValor(new BigDecimal("120.50"));
        dto.setStatus(Status.CRIADO);
        dto.setFormaDePagamentoId(1L);

        publisher.publicarPagamento(dto);

        ArgumentCaptor<PagamentoEventoDto> eventCaptor = ArgumentCaptor.forClass(PagamentoEventoDto.class);
        ArgumentCaptor<MessagePostProcessor> processorCaptor = ArgumentCaptor.forClass(MessagePostProcessor.class);

        verify(rabbitTemplate).convertAndSend(eq("pagamentos.ex"), eq(""), eventCaptor.capture(), processorCaptor.capture());

        PagamentoEventoDto evento = eventCaptor.getValue();
        assertThat(evento.getId()).isEqualTo(42L);
        assertThat(evento.getPedidoId()).isEqualTo(77L);
        assertThat(evento.getStatus()).isEqualTo(Status.CRIADO);

        String json = new ObjectMapper().writeValueAsString(evento);
        assertThat(json).doesNotContain("codigo").doesNotContain("999");

        Message dummyMessage = new Message(new byte[0], new MessageProperties());
        Message processed = processorCaptor.getValue().postProcessMessage(dummyMessage);
        assertThat(processed.getMessageProperties().getDeliveryMode()).isEqualTo(MessageDeliveryMode.PERSISTENT);
        assertThat(processed.getMessageProperties().getMessageId()).isNotBlank();
        assertThat(processed.getMessageProperties().getCorrelationId()).isEqualTo("pagamento-42");
    }

    @Test
    void serviceDevePublicarEventoAoCriarEConfirmarPagamento() {
        PagamentoDto entrada = new PagamentoDto();
        entrada.setPedidoId(10L);
        entrada.setValor(new BigDecimal("50.00"));
        entrada.setNome("Carlos");
        entrada.setNumero("1111");
        entrada.setExpiracao("10/30");
        entrada.setCodigo("123");
        entrada.setFormaDePagamentoId(2L);

        when(repository.save(any(Pagamento.class))).thenAnswer(inv -> {
            Pagamento p = inv.getArgument(0);
            p.setId(5L);
            return p;
        });

        PagamentoDto criado = pagamentoService.criarPagamento(entrada);
        assertThat(criado.getStatus()).isEqualTo(Status.CRIADO);
        verify(eventPublisher).publicarPagamento(any(PagamentoDto.class));

        Pagamento existente = new Pagamento();
        existente.setId(5L);
        existente.setPedidoId(10L);
        existente.setStatus(Status.CRIADO);
        when(repository.findById(5L)).thenReturn(Optional.of(existente));

        pagamentoService.confirmarPagamento(5L);

        verify(pedidoClient).atualizaPagamento(10L);
        verify(eventPublisher, org.mockito.Mockito.times(2)).publicarPagamento(any(PagamentoDto.class));
    }
}
