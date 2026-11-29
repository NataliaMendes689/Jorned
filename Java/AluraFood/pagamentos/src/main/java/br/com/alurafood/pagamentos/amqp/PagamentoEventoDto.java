package br.com.alurafood.pagamentos.amqp;

import br.com.alurafood.pagamentos.dto.PagamentoDto;
import br.com.alurafood.pagamentos.model.Status;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Sanitized payment event payload published to RabbitMQ without card security code (CVV).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PagamentoEventoDto {
    private Long id;
    private BigDecimal valor;
    private String nome;
    private String numero;
    private String expiracao;
    private Status status;
    private Long formaDePagamentoId;
    private Long pedidoId;

    public static PagamentoEventoDto from(PagamentoDto pagamento) {
        return new PagamentoEventoDto(
                pagamento.getId(),
                pagamento.getValor(),
                pagamento.getNome(),
                pagamento.getNumero(),
                pagamento.getExpiracao(),
                pagamento.getStatus(),
                pagamento.getFormaDePagamentoId(),
                pagamento.getPedidoId()
        );
    }
}
