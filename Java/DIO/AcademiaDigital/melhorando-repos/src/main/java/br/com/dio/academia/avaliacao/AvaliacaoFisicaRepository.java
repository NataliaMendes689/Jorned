package br.com.dio.academia.avaliacao;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AvaliacaoFisicaRepository extends JpaRepository<AvaliacaoFisica, Long> {

    /** Traz o aluno na mesma consulta, evitando uma query extra por avaliação (N+1). */
    @EntityGraph(attributePaths = "aluno")
    Page<AvaliacaoFisica> findAllBy(Pageable pagina);
}
