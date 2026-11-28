package com.alura.reservasalas.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.alura.reservasalas.domain.Sala;
import com.alura.reservasalas.domain.StatusReserva;
import com.alura.reservasalas.domain.Usuario;
import com.alura.reservasalas.dto.ReservaRequest;
import com.alura.reservasalas.event.EventoReservaPublisher;
import com.alura.reservasalas.event.ReservaAlteradaEvent;
import com.alura.reservasalas.exception.ConflitoDominioException;
import com.alura.reservasalas.observabilidade.ReservaMetricas;
import com.alura.reservasalas.observabilidade.TracingHelper;
import com.alura.reservasalas.repository.ReservaRepository;
import com.alura.reservasalas.repository.SalaRepository;
import com.alura.reservasalas.repository.UsuarioRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ReservaServiceTest {

    @Mock
    private ReservaRepository reservaRepository;

    @Mock
    private SalaRepository salaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private ObjectProvider<io.micrometer.tracing.Tracer> tracerProvider;

    private SimpleMeterRegistry meterRegistry;
    private EventoReservaPublisher ssePublisher;
    private ReservaService reservaService;

    private Sala sala;
    private Usuario usuario;
    private ReservaRequest request;

    @BeforeEach
    void preparar() {
        meterRegistry = new SimpleMeterRegistry();
        ssePublisher = new EventoReservaPublisher();
        when(tracerProvider.getIfAvailable()).thenReturn(null);
        reservaService = new ReservaService(
                reservaRepository,
                salaRepository,
                usuarioRepository,
                eventPublisher,
                ssePublisher,
                new ReservaMetricas(meterRegistry),
                new TracingHelper(tracerProvider));

        sala = new Sala("Sala principal", 10);
        ReflectionTestUtils.setField(sala, "id", 1L);
        usuario = new Usuario("Ana", "ana@example.com");
        ReflectionTestUtils.setField(usuario, "id", 2L);
        request = new ReservaRequest(
                1L,
                2L,
                LocalDateTime.of(2026, 11, 27, 9, 0),
                LocalDateTime.of(2026, 11, 27, 10, 0));
    }

    @Test
    void criaReservaQuandoSalaEstaLivre() {
        when(salaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(sala));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(usuario));
        when(reservaRepository.existsConflito(
                1L, request.inicio(), request.fim(), StatusReserva.ATIVA, null))
                .thenReturn(false);
        when(reservaRepository.save(any())).thenAnswer(invocacao -> invocacao.getArgument(0));

        var response = reservaService.criar(request);

        assertThat(response.salaId()).isEqualTo(1L);
        assertThat(response.usuarioId()).isEqualTo(2L);
        assertThat(response.status()).isEqualTo(StatusReserva.ATIVA);
        verify(eventPublisher).publishEvent(any(ReservaAlteradaEvent.class));
        assertThat(meterRegistry.get("reservas.criadas.total").counter().count()).isEqualTo(1.0);
    }

    @Test
    void rejeitaSalaInativaAntesDeConsultarConflitos() {
        sala.definirAtiva(false);
        when(salaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(sala));

        assertThatThrownBy(() -> reservaService.criar(request))
                .isInstanceOf(ConflitoDominioException.class)
                .hasMessageContaining("inativa");
        verify(reservaRepository, never()).existsConflito(any(), any(), any(), any(), any());
        assertThat(meterRegistry.get("reservas.conflitos.total").counter().count()).isEqualTo(1.0);
    }

    @Test
    void rejeitaPeriodoSobreposto() {
        when(salaRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(sala));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(usuario));
        when(reservaRepository.existsConflito(
                eq(1L),
                eq(request.inicio()),
                eq(request.fim()),
                any(),
                eq(null)))
                .thenReturn(true);

        assertThatThrownBy(() -> reservaService.criar(request))
                .isInstanceOf(ConflitoDominioException.class)
                .hasMessageContaining("período");
        assertThat(meterRegistry.get("reservas.conflitos.total").counter().count()).isEqualTo(1.0);
    }
}
