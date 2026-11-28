package com.alura.reservasalas.repository;

import com.alura.reservasalas.domain.Reserva;
import com.alura.reservasalas.domain.StatusReserva;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    @Query("""
            select case when count(r) > 0 then true else false end
            from Reserva r
            where r.sala.id = :salaId
              and r.status = :status
              and r.inicio < :fim
              and r.fim > :inicio
              and (:ignorarId is null or r.id <> :ignorarId)
            """)
    boolean existsConflito(
            @Param("salaId") Long salaId,
            @Param("inicio") LocalDateTime inicio,
            @Param("fim") LocalDateTime fim,
            @Param("status") StatusReserva status,
            @Param("ignorarId") Long ignorarId);

    Page<Reserva> findBySalaIdAndInicioLessThanAndFimGreaterThan(
            Long salaId, LocalDateTime fim, LocalDateTime inicio, Pageable pageable);

    @EntityGraph(attributePaths = {"sala", "usuario"})
    List<Reserva> findBySalaIdInAndStatusAndInicioLessThanAndFimGreaterThan(
            Collection<Long> salaIds, StatusReserva status, LocalDateTime fim, LocalDateTime inicio);

    @EntityGraph(attributePaths = {"sala", "usuario"})
    Page<Reserva> findByFimBefore(LocalDateTime referencia, Pageable pageable);

    @EntityGraph(attributePaths = {"sala", "usuario"})
    Page<Reserva> findByInicioBetween(
            LocalDateTime inicioJanela, LocalDateTime fimJanela, Pageable pageable);

    long countByStatus(StatusReserva status);

    long countByInicioBetween(LocalDateTime inicio, LocalDateTime fim);

    long countByStatusAndInicioBetween(StatusReserva status, LocalDateTime inicio, LocalDateTime fim);
}
