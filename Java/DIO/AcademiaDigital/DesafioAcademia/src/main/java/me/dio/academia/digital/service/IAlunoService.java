package me.dio.academia.digital.service;

import java.util.List;
import me.dio.academia.digital.entity.Aluno;
import me.dio.academia.digital.entity.AvaliacaoFisica;
import me.dio.academia.digital.entity.form.AlunoForm;
import me.dio.academia.digital.entity.form.AlunoUpdateForm;

public interface IAlunoService {

  Aluno create(AlunoForm form);

  Aluno get(Long id);

  /** Lista todos os alunos ou só os nascidos em {@code dataDeNascimento} (dd/MM/yyyy). */
  List<Aluno> getAll(String dataDeNascimento);

  Aluno update(Long id, AlunoUpdateForm formUpdate);

  void delete(Long id);

  List<AvaliacaoFisica> getAllAvaliacaoFisicaId(Long id);
}
