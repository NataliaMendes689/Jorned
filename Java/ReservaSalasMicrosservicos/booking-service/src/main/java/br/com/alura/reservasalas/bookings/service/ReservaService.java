package br.com.alura.reservasalas.bookings.service;

import br.com.alura.reservasalas.bookings.client.RoomClient;
import br.com.alura.reservasalas.bookings.domain.Reserva;
import br.com.alura.reservasalas.bookings.domain.StatusReserva;
import br.com.alura.reservasalas.bookings.dto.ReservaRequest;
import br.com.alura.reservasalas.bookings.dto.ReservaResponse;
import br.com.alura.reservasalas.bookings.dto.SalaResumoDto;
import br.com.alura.reservasalas.bookings.event.ReservaCriadaEvent;
import br.com.alura.reservasalas.bookings.event.ReservaRegistradaEvent;
import br.com.alura.reservasalas.bookings.exception.RecursoNaoEncontradoException;
import br.com.alura.reservasalas.bookings.exception.RegraNegocioException;
import br.com.alura.reservasalas.bookings.repository.ReservaRepository;
import br.com.alura.reservasalas.bookings.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReservaService {

    private final ReservaRepository reservaRepository;
    private final RoomClient roomClient;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public ReservaResponse criar(ReservaRequest request, AuthenticatedUser user, String bearerToken) {
        if (!request.fim().isAfter(request.inicio())) {
            throw new RegraNegocioException("Horario final deve ser posterior ao inicial");
        }

        SalaResumoDto sala = roomClient.buscarSala(request.salaId(), bearerToken);
        if (!sala.ativa()) {
            throw new RegraNegocioException("Sala inativa nao pode receber reservas: " + sala.id());
        }

        if (reservaRepository.existsConflito(request.salaId(), request.inicio(), request.fim())) {
            throw new RegraNegocioException("Conflito de horario para a sala " + request.salaId());
        }

        Reserva reserva = new Reserva();
        reserva.setSalaId(request.salaId());
        reserva.setUsuarioId(user.id());
        reserva.setUsuarioEmail(user.email());
        reserva.setInicio(request.inicio());
        reserva.setFim(request.fim());
        reserva.setStatus(StatusReserva.CONFIRMADA);

        Reserva salva = reservaRepository.save(reserva);

        Instant agora = Instant.now();
        long duracaoMinutos = Duration.between(salva.getInicio(), salva.getFim()).toMinutes();

        eventPublisher.publishEvent(new ReservaCriadaEvent(
                UUID.randomUUID().toString(),
                "v1",
                salva.getId(),
                salva.getSalaId(),
                salva.getUsuarioId(),
                salva.getUsuarioEmail(),
                salva.getInicio(),
                salva.getFim(),
                agora
        ));

        eventPublisher.publishEvent(new ReservaRegistradaEvent(
                UUID.randomUUID().toString(),
                "v1",
                salva.getId(),
                salva.getSalaId(),
                salva.getUsuarioId(),
                duracaoMinutos,
                salva.getStatus(),
                agora
        ));

        return toResponse(salva);
    }

    public List<ReservaResponse> listar(AuthenticatedUser user) {
        if ("ADMIN".equals(user.role())) {
            return reservaRepository.findAll().stream().map(this::toResponse).toList();
        }
        return reservaRepository.findAll().stream()
                .filter(r -> r.getUsuarioId().equals(user.id()))
                .map(this::toResponse)
                .toList();
    }

    public ReservaResponse buscarPorId(Long id, AuthenticatedUser user) {
        Reserva reserva = buscarEntidade(id);
        validarAcesso(reserva, user);
        return toResponse(reserva);
    }

    @Transactional
    public void cancelar(Long id, AuthenticatedUser user) {
        Reserva reserva = buscarEntidade(id);
        validarAcesso(reserva, user);
        reserva.setStatus(StatusReserva.CANCELADA);
        reservaRepository.save(reserva);
    }

    private Reserva buscarEntidade(Long id) {
        return reservaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Reserva nao encontrada: " + id));
    }

    private void validarAcesso(Reserva reserva, AuthenticatedUser user) {
        if (!"ADMIN".equals(user.role()) && !reserva.getUsuarioId().equals(user.id())) {
            throw new AccessDeniedException("Usuario nao autorizado para acessar reserva " + reserva.getId());
        }
    }

    private ReservaResponse toResponse(Reserva r) {
        return new ReservaResponse(
                r.getId(),
                r.getSalaId(),
                r.getUsuarioId(),
                r.getUsuarioEmail(),
                r.getInicio(),
                r.getFim(),
                r.getStatus()
        );
    }
}
