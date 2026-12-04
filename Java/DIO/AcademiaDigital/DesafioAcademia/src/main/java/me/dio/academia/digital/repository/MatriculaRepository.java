package me.dio.academia.digital.repository;

import java.util.List;
import me.dio.academia.digital.entity.Matricula;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface MatriculaRepository extends JpaRepository<Matricula, Long> {

  /** Matrículas de alunos que moram no bairro informado (SQL nativo, como na aula). */
  @Query(value = "SELECT * FROM tb_matriculas m "
      + "INNER JOIN tb_alunos a ON m.aluno_id = a.id "
      + "WHERE a.bairro = :bairro", nativeQuery = true)
  List<Matricula> findAlunosMatriculadosBairro(String bairro);
}
