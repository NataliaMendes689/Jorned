package br.com.dio.academia.matricula;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record MatriculaRequest(@NotNull @Positive Long alunoId) {
}
