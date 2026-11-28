package com.alura.reservasalas.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.alura.reservasalas.exception.ConflitoDominioException;
import com.alura.reservasalas.exception.ValidacaoDominioException;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class RegrasDominioTest {

    @Test
    void rejeitaCapacidadeNaoPositiva() {
        assertThatThrownBy(() -> new Sala("Sala principal", 0))
                .isInstanceOf(ValidacaoDominioException.class)
                .hasMessageContaining("positiva");
    }

    @Test
    void rejeitaFimAnteriorAoInicio() {
        Sala sala = new Sala("Sala principal", 10);
        Usuario usuario = new Usuario("Ana", "ana@example.com");
        LocalDateTime inicio = LocalDateTime.of(2026, 11, 27, 10, 0);

        assertThatThrownBy(() -> new Reserva(sala, usuario, inicio, inicio.minusMinutes(1)))
                .isInstanceOf(ValidacaoDominioException.class)
                .hasMessageContaining("posterior");
    }

    @Test
    void cancelamentoSoPodeAcontecerUmaVez() {
        Sala sala = new Sala("Sala principal", 10);
        Usuario usuario = new Usuario("Ana", "ana@example.com");
        LocalDateTime inicio = LocalDateTime.of(2026, 11, 27, 10, 0);
        Reserva reserva = new Reserva(sala, usuario, inicio, inicio.plusHours(1));

        reserva.cancelar();

        assertThat(reserva.getStatus()).isEqualTo(StatusReserva.CANCELADA);
        assertThatThrownBy(reserva::cancelar)
                .isInstanceOf(ConflitoDominioException.class)
                .hasMessageContaining("já está cancelada");
    }
}
