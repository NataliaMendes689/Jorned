package com.alura.reservasalas.service;

import com.alura.reservasalas.domain.Reserva;
import com.alura.reservasalas.domain.Sala;
import com.alura.reservasalas.domain.StatusReserva;
import com.alura.reservasalas.domain.Usuario;
import com.alura.reservasalas.dto.ReservaRequest;
import com.alura.reservasalas.dto.ReservaResponse;
import com.alura.reservasalas.exception.ConflitoDominioException;
import com.alura.reservasalas.exception.RecursoNaoEncontradoException;
import com.alura.reservasalas.repository.ReservaRepository;
import com.alura.reservasalas.repository.SalaRepository;
import com.alura.reservasalas.repository.UsuarioRepository;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ReservaService {

    private final ReservaRepository reservaRepository;
    private final SalaRepository salaRepository;
    private final UsuarioRepository usuarioRepository;

    public ReservaService(
            ReservaRepository reservaRepository,
            SalaRepository salaRepository,
            UsuarioRepository usuarioRepository) {
        this.reservaRepository = reservaRepository;
        this.salaRepository = salaRepository;
        this.usuarioRepository = usuarioRepository;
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
        Sala sala = obterSalaBloqueada(request.salaId());
        validarSalaAtiva(sala);
        Usuario usuario = obterUsuario(request.usuarioId());
        validarConflito(sala, request.inicio(), request.fim(), null);
        return ReservaResponse.from(
                reservaRepository.save(new Reserva(sala, usuario, request.inicio(), request.fim())));
    }

    public ReservaResponse atualizar(Long id, ReservaRequest request) {
        Reserva reserva = obterReserva(id);
        Sala sala = obterSalaBloqueada(request.salaId());
        validarSalaAtiva(sala);
        Usuario usuario = obterUsuario(request.usuarioId());
        validarConflito(sala, request.inicio(), request.fim(), id);
        reserva.atualizar(sala, usuario, request.inicio(), request.fim());
        return ReservaResponse.from(reserva);
    }

    public ReservaResponse cancelar(Long id) {
        Reserva reserva = obterReserva(id);
        reserva.cancelar();
        return ReservaResponse.from(reserva);
    }

    private void validarConflito(Sala sala, LocalDateTime inicio, LocalDateTime fim, Long ignorarId) {
        if (inicio != null && fim != null && fim.isAfter(inicio)
                && reservaRepository.existsConflito(
                        sala.getId(), inicio, fim, StatusReserva.ATIVA, ignorarId)) {
            throw new ConflitoDominioException("A sala já possui uma reserva ativa nesse período.");
        }
    }

    private static void validarSalaAtiva(Sala sala) {
        if (!sala.isAtiva()) {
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
