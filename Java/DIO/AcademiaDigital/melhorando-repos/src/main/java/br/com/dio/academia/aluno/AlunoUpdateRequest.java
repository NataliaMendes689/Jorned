package br.com.dio.academia.aluno;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** O CPF identifica o aluno e não muda depois do cadastro. */
public record AlunoUpdateRequest(
        @NotBlank @Size(min = 3, max = 50) String nome,
        @NotBlank @Size(min = 3, max = 50) String bairro,
        @NotNull @Past LocalDate dataDeNascimento) {
}
