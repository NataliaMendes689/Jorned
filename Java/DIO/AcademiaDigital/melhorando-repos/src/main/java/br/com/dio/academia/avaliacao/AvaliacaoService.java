package br.com.dio.academia.avaliacao;

import br.com.dio.academia.aluno.Aluno;
import br.com.dio.academia.aluno.AlunoRepository;
import br.com.dio.academia.erro.NaoEncontradoException;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AvaliacaoService {

    private final AvaliacaoFisicaRepository avaliacoes;
    private final AlunoRepository alunos;
    private final Clock clock;

    AvaliacaoService(AvaliacaoFisicaRepository avaliacoes, AlunoRepository alunos, Clock clock) {
        this.avaliacoes = avaliacoes;
        this.alunos = alunos;
        this.clock = clock;
    }

    public AvaliacaoResponse criar(AvaliacaoRequest pedido) {
        Aluno aluno = alunos.findById(pedido.alunoId())
                .orElseThrow(() -> new NaoEncontradoException("Aluno " + pedido.alunoId() + " não encontrado."));
        AvaliacaoFisica avaliacao = aluno.avaliar(pedido.peso(), pedido.altura(), LocalDateTime.now(clock));
        return AvaliacaoResponse.de(avaliacoes.save(avaliacao));
    }

    @Transactional(readOnly = true)
    public Page<AvaliacaoResponse> listar(Pageable pagina) {
        return avaliacoes.findAllBy(pagina).map(AvaliacaoResponse::de);
    }

    /** Tira a avaliação da lista do aluno; o orphanRemoval apaga a linha. */
    public void excluir(Long id) {
        AvaliacaoFisica avaliacao = avaliacoes.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Avaliação " + id + " não encontrada."));
        avaliacao.getAluno().removerAvaliacao(avaliacao);
    }
}
