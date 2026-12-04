package br.com.dio.academia.matricula;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MatriculaRepository extends JpaRepository<Matricula, Long> {

    boolean existsByAlunoId(Long alunoId);

    void deleteByAlunoId(Long alunoId);

    /** Aluno carregado junto (EntityGraph): uma consulta só, seja qual for o número de matrículas. */
    @EntityGraph(attributePaths = "aluno")
    List<Matricula> findAllByOrderByIdAsc();

    /** JPQL com join fetch no lugar do SQL nativo da aula. */
    @Query("select m from Matricula m join fetch m.aluno a where a.bairro = :bairro order by m.id")
    List<Matricula> buscarPorBairro(String bairro);
}
