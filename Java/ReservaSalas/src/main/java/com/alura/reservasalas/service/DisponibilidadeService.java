package com.alura.reservasalas.service;

import com.alura.reservasalas.cache.CacheNames;
import com.alura.reservasalas.domain.Reserva;
import com.alura.reservasalas.domain.Sala;
import com.alura.reservasalas.domain.StatusReserva;
import com.alura.reservasalas.dto.DisponibilidadeSalaResponse;
import com.alura.reservasalas.dto.PaginaDisponibilidadeResponse;
import com.alura.reservasalas.exception.ValidacaoDominioException;
import com.alura.reservasalas.observabilidade.ReservaMetricas;
import com.alura.reservasalas.observabilidade.TracingHelper;
import com.alura.reservasalas.repository.ReservaRepository;
import com.alura.reservasalas.repository.SalaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DisponibilidadeService {

    private final SalaRepository salaRepository;
    private final ReservaRepository reservaRepository;
    private final CacheManager cacheManager;
    private final ReservaMetricas metricas;
    private final TracingHelper tracingHelper;

    public DisponibilidadeService(
            SalaRepository salaRepository,
            ReservaRepository reservaRepository,
            CacheManager cacheManager,
            ReservaMetricas metricas,
            TracingHelper tracingHelper) {
        this.salaRepository = salaRepository;
        this.reservaRepository = reservaRepository;
        this.cacheManager = cacheManager;
        this.metricas = metricas;
        this.tracingHelper = tracingHelper;
    }

    @Transactional(readOnly = true)
    public PaginaDisponibilidadeResponse consultarDisponibilidade(
            LocalDateTime inicio,
            LocalDateTime fim,
            Long salaId,
            Integer capacidadeMinima,
            String localizacao,
            int page,
            int size) {
        long inicioNanos = System.nanoTime();
        String statusOperacao = "sucesso";
        try {
            validarParametros(inicio, fim, capacidadeMinima, page, size);
            String locFiltro = (localizacao == null || localizacao.isBlank()) ? null : localizacao.trim();
            String chave = String.format("%s|%s|%s|%s|%s|%d|%d",
                    salaId, capacidadeMinima, locFiltro, inicio, fim, page, size);

            tracingHelper.enriquecerSpanReserva(salaId, locFiltro, "CONSULTA_DISPONIBILIDADE");
            Cache cache = cacheManager.getCache(CacheNames.DISPONIBILIDADE);
            if (cache == null) {
                return calcularDisponibilidade(inicio, fim, salaId, capacidadeMinima, locFiltro, page, size);
            }
            return cache.get(chave, () ->
                    calcularDisponibilidade(inicio, fim, salaId, capacidadeMinima, locFiltro, page, size));
        } catch (RuntimeException ex) {
            statusOperacao = "erro";
            throw ex;
        } finally {
            metricas.registrarLatencia("consultar_disponibilidade", statusOperacao, System.nanoTime() - inicioNanos);
        }
    }

    private PaginaDisponibilidadeResponse calcularDisponibilidade(
            LocalDateTime inicio,
            LocalDateTime fim,
            Long salaId,
            Integer capacidadeMinima,
            String localizacao,
            int page,
            int size) {
        Page<Sala> salas = salaRepository.buscarAtivasComFiltros(
                salaId, capacidadeMinima, localizacao, PageRequest.of(page, size));

        if (salas.isEmpty()) {
            return new PaginaDisponibilidadeResponse(
                    List.of(), page, size, salas.getTotalElements(), salas.getTotalPages());
        }

        List<Long> salaIds = salas.getContent().stream().map(Sala::getId).toList();
        List<Reserva> conflitos = reservaRepository
                .findBySalaIdInAndStatusAndInicioLessThanAndFimGreaterThan(
                        salaIds, StatusReserva.ATIVA, fim, inicio);

        Map<Long, Long> contagemConflitos = conflitos.stream()
                .collect(Collectors.groupingBy(r -> r.getSala().getId(), Collectors.counting()));

        List<DisponibilidadeSalaResponse> itens = salas.getContent().stream()
                .map(sala -> {
                    long qtdConflitos = contagemConflitos.getOrDefault(sala.getId(), 0L);
                    return new DisponibilidadeSalaResponse(
                            sala.getId(),
                            sala.getNome(),
                            sala.getCapacidade(),
                            sala.getLocalizacao(),
                            inicio,
                            fim,
                            qtdConflitos == 0,
                            qtdConflitos);
                })
                .toList();

        return new PaginaDisponibilidadeResponse(
                itens,
                salas.getNumber(),
                salas.getSize(),
                salas.getTotalElements(),
                salas.getTotalPages());
    }

    private static void validarParametros(
            LocalDateTime inicio,
            LocalDateTime fim,
            Integer capacidadeMinima,
            int page,
            int size) {
        if (inicio == null || fim == null) {
            throw new ValidacaoDominioException("Os horários de início e fim são obrigatórios.");
        }
        if (!fim.isAfter(inicio)) {
            throw new ValidacaoDominioException("O fim da consulta deve ser posterior ao início.");
        }
        if (capacidadeMinima != null && capacidadeMinima < 1) {
            throw new ValidacaoDominioException("A capacidade mínima deve ser positiva.");
        }
        if (page < 0 || size < 1 || size > 100) {
            throw new ValidacaoDominioException("Parâmetros de paginação inválidos (page >= 0, 1 <= size <= 100).");
        }
    }
}
