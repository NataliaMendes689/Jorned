package br.com.alurafood.avaliacao.avaliacao.service;

import br.com.alurafood.avaliacao.avaliacao.dto.AvaliacaoRegistroDto;
import br.com.alurafood.avaliacao.avaliacao.dto.PagamentoDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Slf4j
@Service
public class AvaliacaoService {

    private final ConcurrentMap<Long, AvaliacaoRegistroDto> registrosPorPagamento = new ConcurrentHashMap<>();

    public boolean registrarSolicitacaoAvaliacao(PagamentoDto pagamento) {
        AvaliacaoRegistroDto novo = new AvaliacaoRegistroDto(
                pagamento.getId(),
                pagamento.getPedidoId(),
                pagamento.getNome(),
                pagamento.getValor(),
                pagamento.getStatus(),
                Instant.now()
        );

        AvaliacaoRegistroDto anterior = registrosPorPagamento.putIfAbsent(pagamento.getId(), novo);
        if (anterior != null) {
            log.info(
                    "Solicitacao de avaliacao ja registrada para pagamentoId={}; evento duplicado ignorado",
                    pagamento.getId()
            );
            return false;
        }

        log.info(
                "Registro de avaliacao criado: pagamentoId={}, pedidoId={}, status={}",
                novo.pagamentoId(),
                novo.pedidoId(),
                novo.statusPagamento()
        );
        return true;
    }

    public Collection<AvaliacaoRegistroDto> listarTodas() {
        return List.copyOf(registrosPorPagamento.values());
    }

    public Optional<AvaliacaoRegistroDto> buscarPorPagamentoId(Long pagamentoId) {
        return Optional.ofNullable(registrosPorPagamento.get(pagamentoId));
    }
}
