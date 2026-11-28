package com.alura.reservasalas.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.alura.reservasalas.domain.Reserva;
import com.alura.reservasalas.domain.Sala;
import com.alura.reservasalas.domain.StatusReserva;
import com.alura.reservasalas.domain.Usuario;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class ReservaRepositoryTest {

    @Autowired
    private ReservaRepository reservaRepository;

    @Autowired
    private SalaRepository salaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    private Sala sala;
    private Usuario usuario;
    private LocalDateTime inicio;
    private LocalDateTime fim;

    @BeforeEach
    void preparar() {
        sala = salaRepository.save(new Sala("Sala principal", 10));
        usuario = usuarioRepository.save(new Usuario("Ana", "ana@example.com"));
        inicio = LocalDateTime.of(2026, 11, 27, 9, 0);
        fim = inicio.plusHours(1);
        reservaRepository.save(new Reserva(sala, usuario, inicio, fim));
    }

    @Test
    void consideraSobreposicaoMasPermiteIntervalosAdjacentes() {
        assertThat(reservaRepository.existsConflito(
                sala.getId(), inicio.plusMinutes(30), fim.plusMinutes(30), StatusReserva.ATIVA, null))
                .isTrue();
        assertThat(reservaRepository.existsConflito(
                sala.getId(), fim, fim.plusHours(1), StatusReserva.ATIVA, null))
                .isFalse();
        assertThat(reservaRepository.existsConflito(
                sala.getId(), inicio.minusHours(1), inicio, StatusReserva.ATIVA, null))
                .isFalse();
    }

    @Test
    void ignoraReservaCanceladaEPermiteExcluirReservaAtualDaEdicao() {
        Reserva existente = reservaRepository.findAll().get(0);
        existente.cancelar();

        assertThat(reservaRepository.existsConflito(
                sala.getId(), inicio, fim, StatusReserva.ATIVA, null))
                .isFalse();

        existente = new Reserva(sala, usuario, inicio, fim);
        existente = reservaRepository.save(existente);
        assertThat(reservaRepository.existsConflito(
                sala.getId(), inicio, fim, StatusReserva.ATIVA, existente.getId()))
                .isFalse();
    }
}
