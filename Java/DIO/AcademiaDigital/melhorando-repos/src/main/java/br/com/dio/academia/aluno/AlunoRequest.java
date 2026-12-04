package br.com.dio.academia.aluno;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.hibernate.validator.constraints.br.CPF;

/** O CPF pode vir com ou sem máscara; é guardado só com os 11 dígitos. */
public record AlunoRequest(
        @NotBlank @Size(min = 3, max = 50) String nome,
        @NotBlank @CPF String cpf,
        @NotBlank @Size(min = 3, max = 50) String bairro,
        @NotNull @Past LocalDate dataDeNascimento) {
}
