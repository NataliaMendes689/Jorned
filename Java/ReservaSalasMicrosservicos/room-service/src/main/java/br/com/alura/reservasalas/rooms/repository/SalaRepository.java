package br.com.alura.reservasalas.rooms.repository;

import br.com.alura.reservasalas.rooms.domain.Sala;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalaRepository extends JpaRepository<Sala, Long> {
    boolean existsByNome(String nome);
}
