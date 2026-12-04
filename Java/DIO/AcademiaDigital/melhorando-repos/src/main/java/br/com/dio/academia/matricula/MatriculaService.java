package br.com.dio.academia.matricula;

import br.com.dio.academia.aluno.Aluno;
import br.com.dio.academia.aluno.AlunoRepository;
import br.com.dio.academia.erro.ConflitoException;
import br.com.dio.academia.erro.NaoEncontradoException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class MatriculaService {

    private final MatriculaRepository matriculas;
    private final AlunoRepository alunos;
    private final Clock clock;

    MatriculaService(MatriculaRepository matriculas, AlunoRepository alunos, Clock clock) {
        this.matriculas = matriculas;
        this.alunos = alunos;
        this.clock = clock;
    }

    public MatriculaResponse criar(MatriculaRequest pedido) {
        Aluno aluno = alunos.findById(pedido.alunoId())
                .orElseThrow(() -> new NaoEncontradoException("Aluno " + pedido.alunoId() + " não encontrado."));
        if (matriculas.existsByAlunoId(aluno.getId())) {
            throw new ConflitoException("O aluno " + aluno.getId() + " já está matriculado.");
        }
        return MatriculaResponse.de(matriculas.save(new Matricula(aluno, LocalDateTime.now(clock))));
    }

    @Transactional(readOnly = true)
    public List<MatriculaResponse> listar(String bairro) {
        List<Matricula> encontradas = bairro == null
                ? matriculas.findAllByOrderByIdAsc()
                : matriculas.buscarPorBairro(bairro);
        return encontradas.stream().map(MatriculaResponse::de).toList();
    }

    public void cancelar(Long id) {
        Matricula matricula = matriculas.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Matrícula " + id + " não encontrada."));
        matriculas.delete(matricula);
    }
}
