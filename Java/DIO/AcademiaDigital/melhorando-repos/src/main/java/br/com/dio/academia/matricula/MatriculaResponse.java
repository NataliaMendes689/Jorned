package br.com.dio.academia.matricula;

import java.time.LocalDateTime;

public record MatriculaResponse(Long id, Long alunoId, String alunoNome, String bairro, LocalDateTime dataDaMatricula) {

    static MatriculaResponse de(Matricula matricula) {
        return new MatriculaResponse(matricula.getId(), matricula.getAluno().getId(), matricula.getAluno().getNome(),
                matricula.getAluno().getBairro(), matricula.getDataDaMatricula());
    }
}
