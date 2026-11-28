package com.alura.reservasalas.repository;

import com.alura.reservasalas.domain.LembreteReserva;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LembreteReservaRepository extends JpaRepository<LembreteReserva, Long> {

    boolean existsByReservaIdAndTipo(Long reservaId, String tipo);

    long countByCriadoEmBetween(LocalDateTime inicio, LocalDateTime fim);
}
