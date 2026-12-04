package me.dio.academia.digital.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "tb_matriculas")
public class Matricula {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @OneToOne(cascade = CascadeType.ALL)
  @JoinColumn(name = "aluno_id")
  private Aluno aluno;

  @JsonFormat(pattern = "dd/MM/yyyy HH:mm:ss")
  private LocalDateTime dataDaMatricula = LocalDateTime.now();

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }
  public Aluno getAluno() { return aluno; }
  public void setAluno(Aluno aluno) { this.aluno = aluno; }
  public LocalDateTime getDataDaMatricula() { return dataDaMatricula; }
  public void setDataDaMatricula(LocalDateTime dataDaMatricula) { this.dataDaMatricula = dataDaMatricula; }
}
