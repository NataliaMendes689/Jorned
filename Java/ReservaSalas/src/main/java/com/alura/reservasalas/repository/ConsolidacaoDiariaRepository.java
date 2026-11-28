package com.alura.reservasalas.repository;

import com.alura.reservasalas.domain.ConsolidacaoDiaria;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConsolidacaoDiariaRepository extends JpaRepository<ConsolidacaoDiaria, Long> {

    Optional<ConsolidacaoDiaria> findByDataReferencia(LocalDate dataReferencia);
}
