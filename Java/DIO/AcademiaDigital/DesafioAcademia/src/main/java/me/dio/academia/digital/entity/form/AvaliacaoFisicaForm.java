package me.dio.academia.digital.entity.form;

import jakarta.validation.constraints.Positive;

public class AvaliacaoFisicaForm {

  @Positive(message = "O Id do aluno precisa ser positivo.")
  private Long alunoId;

  @Positive(message = "'${validatedValue}' precisa ser positivo.")
  private double peso;

  @Positive(message = "'${validatedValue}' precisa ser positivo.")
  private double altura;

  public Long getAlunoId() { return alunoId; }
  public void setAlunoId(Long alunoId) { this.alunoId = alunoId; }
  public double getPeso() { return peso; }
  public void setPeso(double peso) { this.peso = peso; }
  public double getAltura() { return altura; }
  public void setAltura(double altura) { this.altura = altura; }
}
