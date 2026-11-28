package com.alura.reservasalas.service;

import com.alura.reservasalas.domain.Reserva;
import com.alura.reservasalas.domain.Sala;
import com.alura.reservasalas.domain.StatusReserva;
import com.alura.reservasalas.domain.Usuario;
import com.alura.reservasalas.dto.ReservaRequest;
import com.alura.reservasalas.dto.ReservaResponse;
import com.alura.reservasalas.event.EventoReserva;
import com.alura.reservasalas.event.EventoReservaPublisher;
import com.alura.reservasalas.event.ReservaAlteradaEvent;
import com.alura.reservasalas.exception.ConflitoDominioException;
import com.alura.reservasalas.exception.RecursoNaoEncontradoException;
import com.alura.reservasalas.observabilidade.ReservaMetricas;
import com.alura.reservasalas.observabilidade.TracingHelper;
import com.alura.reservasalas.repository.ReservaRepository;
import com.alura.reservasalas.repository.SalaRepository;
import com.alura.reservasalas.repository.UsuarioRepository;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ReservaService {

    private static final Logger log = LoggerFactory.getLogger(ReservaService.class);

    private final ReservaRepository reservaRepository;
    private final SalaRepository salaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final EventoReservaPublisher ssePublisher;
    private final ReservaMetricas metricas;
    private final TracingHelper tracingHelper;

    public ReservaService(
            ReservaRepository reservaRepository,
            SalaRepository salaRepository,
            UsuarioRepository usuarioRepository,
            ApplicationEventPublisher eventPublisher,
            EventoReservaPublisher ssePublisher,
            ReservaMetricas metricas,
            TracingHelper tracingHelper) {
        this.reservaRepository = reservaRepository;
        this.salaRepository = salaRepository;
        this.usuarioRepository = usuarioRepository;
        this.eventPublisher = eventPublisher;
        this.ssePublisher = ssePublisher;
        this.metricas = metricas;
        this.tracingHelper = tracingHelper;
    }

    @Transactional(readOnly = true)
    public Page<ReservaResponse> listar(Pageable pageable) {
        return reservaRepository.findAll(pageable).map(ReservaResponse::from);
    }

    @Transactional(readOnly = true)
    public ReservaResponse buscar(Long id) {
        return ReservaResponse.from(obterReserva(id));
    }

    public ReservaResponse criar(ReservaRequest request) {
        long inicioNanos = System.nanoTime();
        String statusOperacao = "sucesso";
        try {
            Sala sala = obterSalaBloqueada(request.salaId());
            validarSalaAtiva(sala);
            Usuario usuario = obterUsuario(request.usuarioId());
            validarConflito(sala, request.inicio(), request.fim(), null);

            Reserva salva = reservaRepository.save(
                    new Reserva(sala, usuario, request.inicio(), request.fim()));
            ReservaResponse response = ReservaResponse.from(salva);

            tracingHelper.enriquecerSpanReserva(sala.getId(), sala.getNome(), salva.getStatus().name());
            metricas.registrarCriada(sala.getNome());
            publicarAlteracao(salva, EventoReservaPublisher.TIPO_CONFIRMADA, "CRIACAO_RESERVA");
            log.info("Reserva criada id={} sala={} status={}", salva.getId(), sala.getNome(), salva.getStatus());
            return response;
        } catch (RuntimeException ex) {
            statusOperacao = "erro";
            throw ex;
        } finally {
            metricas.registrarLatencia("criar_reserva", statusOperacao, System.nanoTime() - inicioNanos);
        }
    }

    public ReservaResponse atualizar(Long id, ReservaRequest request) {
        long inicioNanos = System.nanoTime();
        String statusOperacao = "sucesso";
        try {
            Reserva reserva = obterReserva(id);
            Sala sala = obterSalaBloqueada(request.salaId());
            validarSalaAtiva(sala);
            Usuario usuario = obterUsuario(request.usuarioId());
            validarConflito(sala, request.inicio(), request.fim(), id);

            reserva.atualizar(sala, usuario, request.inicio(), request.fim());
            ReservaResponse response = ReservaResponse.from(reserva);

            tracingHelper.enriquecerSpanReserva(sala.getId(), sala.getNome(), reserva.getStatus().name());
            publicarAlteracao(reserva, EventoReservaPublisher.TIPO_ATUALIZADA, "ATUALIZACAO_RESERVA");
            log.info("Reserva atualizada id={} sala={} status={}", reserva.getId(), sala.getNome(), reserva.getStatus());
            return response;
        } catch (RuntimeException ex) {
            statusOperacao = "erro";
            throw ex;
        } finally {
            metricas.registrarLatencia("atualizar_reserva", statusOperacao, System.nanoTime() - inicioNanos);
        }
    }

    public ReservaResponse cancelar(Long id) {
        long inicioNanos = System.nanoTime();
        String statusOperacao = "sucesso";
        try {
            Reserva reserva = obterReserva(id);
            reserva.cancelar();
            ReservaResponse response = ReservaResponse.from(reserva);

            tracingHelper.enriquecerSpanReserva(
                    reserva.getSala().getId(), reserva.getSala().getNome(), reserva.getStatus().name());
            metricas.registrarCancelada(reserva.getSala().getNome());
            publicarAlteracao(reserva, EventoReservaPublisher.TIPO_CANCELADA, "CANCELAMENTO_RESERVA");
            log.info("Reserva cancelada id={} sala={}", reserva.getId(), reserva.getSala().getNome());
            return response;
        } catch (RuntimeException ex) {
            statusOperacao = "erro";
            throw ex;
        } finally {
            metricas.registrarLatencia("cancelar_reserva", statusOperacao, System.nanoTime() - inicioNanos);
        }
    }

    private void publicarAlteracao(Reserva reserva, String tipoSse, String motivo) {
        Long salaId = reserva.getSala().getId();
        eventPublisher.publishEvent(new ReservaAlteradaEvent(salaId, reserva.getId(), motivo));
        ssePublisher.publicar(new EventoReserva(
                UUID.randomUUID().toString(),
                tipoSse,
                reserva.getId(),
                salaId,
                reserva.getSala().getNome(),
                reserva.getUsuario().getId(),
                reserva.getInicio(),
                reserva.getFim(),
                reserva.getStatus().name(),
                tracingHelper.traceIdAtual(),
                Instant.now()));
    }

    private void validarConflito(Sala sala, LocalDateTime inicio, LocalDateTime fim, Long ignorarId) {
        if (inicio != null && fim != null && fim.isAfter(inicio)
                && reservaRepository.existsConflito(
                        sala.getId(), inicio, fim, StatusReserva.ATIVA, ignorarId)) {
            metricas.registrarConflito(sala.getNome(), "SOBREPOSICAO_HORARIO");
            tracingHelper.enriquecerSpanReserva(sala.getId(), sala.getNome(), "CONFLITO");
            throw new ConflitoDominioException("A sala já possui uma reserva ativa nesse período.");
        }
    }

    private void validarSalaAtiva(Sala sala) {
        if (!sala.isAtiva()) {
            metricas.registrarConflito(sala.getNome(), "SALA_INATIVA");
            tracingHelper.enriquecerSpanReserva(sala.getId(), sala.getNome(), "SALA_INATIVA");
            throw new ConflitoDominioException("Não é permitido reservar uma sala inativa.");
        }
    }

    private Sala obterSalaBloqueada(Long id) {
        return salaRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Sala", id));
    }

    private Usuario obterUsuario(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário", id));
    }

    private Reserva obterReserva(Long id) {
        return reservaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Reserva", id));
    }
}
