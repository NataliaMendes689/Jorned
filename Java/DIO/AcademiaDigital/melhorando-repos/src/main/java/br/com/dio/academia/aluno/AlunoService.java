package br.com.dio.academia.aluno;

import br.com.dio.academia.avaliacao.AvaliacaoResponse;
import br.com.dio.academia.erro.ConflitoException;
import br.com.dio.academia.erro.NaoEncontradoException;
import br.com.dio.academia.erro.RegraNegocioException;
import br.com.dio.academia.matricula.MatriculaRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AlunoService {

    static final int IDADE_MINIMA = 12;
    private static final LocalDate NASCIMENTO_MAIS_ANTIGO = LocalDate.of(1900, 1, 1);

    private final AlunoRepository alunos;
    private final MatriculaRepository matriculas;
    private final Clock clock;

    AlunoService(AlunoRepository alunos, MatriculaRepository matriculas, Clock clock) {
        this.alunos = alunos;
        this.matriculas = matriculas;
        this.clock = clock;
    }

    public AlunoResponse criar(AlunoRequest pedido) {
        String cpf = pedido.cpf().replaceAll("\\D", "");
        if (alunos.existsByCpf(cpf)) {
            throw new ConflitoException("Já existe aluno com o CPF " + cpf + ".");
        }
        exigirIdadeMinima(pedido.dataDeNascimento());
        Aluno aluno = new Aluno(pedido.nome(), cpf, pedido.bairro(), pedido.dataDeNascimento());
        return AlunoResponse.de(alunos.save(aluno));
    }

    @Transactional(readOnly = true)
    public AlunoResponse buscar(Long id) {
        return AlunoResponse.de(carregar(id));
    }

    /** Filtra por intervalo de nascimento; um extremo vazio fica aberto. */
    @Transactional(readOnly = true)
    public Page<AlunoResponse> listar(LocalDate nascidoDe, LocalDate nascidoAte, Pageable pagina) {
        LocalDate de = nascidoDe == null ? NASCIMENTO_MAIS_ANTIGO : nascidoDe;
        LocalDate ate = nascidoAte == null ? LocalDate.now(clock) : nascidoAte;
        if (de.isAfter(ate)) {
            throw new RegraNegocioException("nascidoDe deve ser anterior ou igual a nascidoAte.");
        }
        return alunos.findByDataDeNascimentoBetween(de, ate, pagina).map(AlunoResponse::de);
    }

    public AlunoResponse atualizar(Long id, AlunoUpdateRequest pedido) {
        Aluno aluno = carregar(id);
        exigirIdadeMinima(pedido.dataDeNascimento());
        aluno.atualizar(pedido.nome(), pedido.bairro(), pedido.dataDeNascimento());
        return AlunoResponse.de(aluno);
    }

    /** A matrícula aponta para o aluno, então sai antes; as avaliações saem pelo cascade. */
    public void excluir(Long id) {
        Aluno aluno = carregar(id);
        matriculas.deleteByAlunoId(id);
        alunos.delete(aluno);
    }

    @Transactional(readOnly = true)
    public List<AvaliacaoResponse> avaliacoes(Long id) {
        return carregar(id).getAvaliacoes().stream().map(AvaliacaoResponse::de).toList();
    }

    private Aluno carregar(Long id) {
        return alunos.findById(id).orElseThrow(() -> new NaoEncontradoException("Aluno " + id + " não encontrado."));
    }

    private void exigirIdadeMinima(LocalDate nascimento) {
        if (nascimento.plusYears(IDADE_MINIMA).isAfter(LocalDate.now(clock))) {
            throw new RegraNegocioException("O aluno precisa ter pelo menos " + IDADE_MINIMA + " anos.");
        }
    }
}
