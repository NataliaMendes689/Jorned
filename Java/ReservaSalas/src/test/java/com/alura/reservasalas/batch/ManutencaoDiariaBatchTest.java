package com.alura.reservasalas.batch;

import static org.assertj.core.api.Assertions.assertThat;

import com.alura.reservasalas.domain.ConsolidacaoDiaria;
import com.alura.reservasalas.domain.Reserva;
import com.alura.reservasalas.domain.Sala;
import com.alura.reservasalas.domain.StatusReserva;
import com.alura.reservasalas.domain.Usuario;
import com.alura.reservasalas.dto.ExecucaoBatchResponse;
import com.alura.reservasalas.repository.ConsolidacaoDiariaRepository;
import com.alura.reservasalas.repository.LembreteReservaRepository;
import com.alura.reservasalas.repository.ReservaRepository;
import com.alura.reservasalas.repository.SalaRepository;
import com.alura.reservasalas.repository.UsuarioRepository;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class ManutencaoDiariaBatchTest {

    @Autowired
    private ManutencaoDiariaService manutencaoDiariaService;

    @Autowired
    private SalaRepository salaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ReservaRepository reservaRepository;

    @Autowired
    private LembreteReservaRepository lembreteReservaRepository;

    @Autowired
    private ConsolidacaoDiariaRepository consolidacaoDiariaRepository;

    private Reserva reservaVencida;
    private Reserva reservaProxima;
    private Reserva reservaDistante;

    @BeforeEach
    void preparar() {
        lembreteReservaRepository.deleteAll();
        consolidacaoDiariaRepository.deleteAll();
        reservaRepository.deleteAll();
        salaRepository.deleteAll();
        usuarioRepository.deleteAll();

        Sala sala = salaRepository.save(new Sala("Sala Batch", 15, "Andar 2"));
        Usuario usuario = usuarioRepository.save(new Usuario("Bruno", "bruno@example.com"));

        LocalDateTime referencia = LocalDateTime.of(2026, 12, 10, 2, 0);
        reservaVencida = reservaRepository.save(new Reserva(
                sala, usuario, referencia.minusHours(5), referencia.minusHours(2)));
        reservaProxima = reservaRepository.save(new Reserva(
                sala, usuario, referencia.plusHours(8), referencia.plusHours(10)));
        reservaDistante = reservaRepository.save(new Reserva(
                sala, usuario, referencia.plusDays(3), referencia.plusDays(3).plusHours(1)));
    }

    @Test
    void executaExpiracaoLembretesConsolidacaoComIdempotencia() {
        LocalDateTime referencia = LocalDateTime.of(2026, 12, 10, 2, 0);

        ExecucaoBatchResponse primeiraExecucao = manutencaoDiariaService.executar(referencia, false);
        assertThat(primeiraExecucao.status()).isEqualTo("COMPLETED");

        Reserva vencidaAtualizada = reservaRepository.findById(reservaVencida.getId()).orElseThrow();
        Reserva proximaAtualizada = reservaRepository.findById(reservaProxima.getId()).orElseThrow();
        Reserva distanteAtualizada = reservaRepository.findById(reservaDistante.getId()).orElseThrow();

        assertThat(vencidaAtualizada.getStatus()).isEqualTo(StatusReserva.EXPIRADA);
        assertThat(vencidaAtualizada.getExpiradaEm()).isNotNull();
        assertThat(proximaAtualizada.getStatus()).isEqualTo(StatusReserva.ATIVA);
        assertThat(proximaAtualizada.isLembreteEnviado()).isTrue();
        assertThat(distanteAtualizada.isLembreteEnviado()).isFalse();

        assertThat(lembreteReservaRepository.count()).isEqualTo(1L);
        ConsolidacaoDiaria consolidacao = consolidacaoDiariaRepository
                .findByDataReferencia(referencia.toLocalDate())
                .orElseThrow();
        assertThat(consolidacao.getTotalReservas()).isEqualTo(3L);
        assertThat(consolidacao.getTotalExpiradas()).isEqualTo(1L);
        assertThat(consolidacao.getTotalAtivas()).isEqualTo(2L);
        assertThat(consolidacao.getTotalLembretesGerados()).isEqualTo(1L);

        // Segunda chamada no mesmo dia sem reprocessar deve ser idempotente
        ExecucaoBatchResponse repetida = manutencaoDiariaService.executar(referencia, false);
        assertThat(repetida.status()).isEqualTo("JA_EXECUTADO_HOJE");

        // Reprocessamento explícito não deve duplicar lembretes nem consolidações
        ExecucaoBatchResponse reprocessada = manutencaoDiariaService.executar(referencia, true);
        assertThat(reprocessada.status()).isEqualTo("COMPLETED");
        assertThat(lembreteReservaRepository.count()).isEqualTo(1L);
        assertThat(consolidacaoDiariaRepository.count()).isEqualTo(1L);
    }
}
