package br.com.alura.reservasalas.bookings.repository;

import br.com.alura.reservasalas.bookings.domain.Reserva;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    @Query("""
            SELECT COUNT(r) > 0 FROM Reserva r
            WHERE r.salaId = :salaId
              AND r.status = br.com.alura.reservasalas.bookings.domain.StatusReserva.CONFIRMADA
              AND r.inicio < :fim
              AND r.fim > :inicio
            """)
    boolean existsConflito(
            @Param("salaId") Long salaId,
            @Param("inicio") LocalDateTime inicio,
            @Param("fim") LocalDateTime fim
    );
}
