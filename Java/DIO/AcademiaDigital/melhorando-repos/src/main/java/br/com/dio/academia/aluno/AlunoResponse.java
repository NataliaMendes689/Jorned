package br.com.dio.academia.aluno;

import java.time.LocalDate;

public record AlunoResponse(Long id, String nome, String cpf, String bairro, LocalDate dataDeNascimento) {

    static AlunoResponse de(Aluno aluno) {
        return new AlunoResponse(aluno.getId(), aluno.getNome(), aluno.getCpf(), aluno.getBairro(),
                aluno.getDataDeNascimento());
    }
}
