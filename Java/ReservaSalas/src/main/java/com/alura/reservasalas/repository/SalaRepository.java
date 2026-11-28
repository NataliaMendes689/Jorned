package com.alura.reservasalas.repository;

import com.alura.reservasalas.domain.Sala;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SalaRepository extends JpaRepository<Sala, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Sala s where s.id = :id")
    Optional<Sala> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select s from Sala s
            where s.ativa = true
              and (:salaId is null or s.id = :salaId)
              and (:capacidadeMinima is null or s.capacidade >= :capacidadeMinima)
              and (:localizacao is null or lower(s.localizacao) like lower(concat('%', :localizacao, '%')))
            order by s.id asc
            """)
    Page<Sala> buscarAtivasComFiltros(
            @Param("salaId") Long salaId,
            @Param("capacidadeMinima") Integer capacidadeMinima,
            @Param("localizacao") String localizacao,
            Pageable pageable);
}
