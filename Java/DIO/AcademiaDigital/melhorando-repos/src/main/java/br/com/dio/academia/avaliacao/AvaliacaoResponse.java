package br.com.dio.academia.avaliacao;

import java.time.LocalDateTime;

public record AvaliacaoResponse(Long id, Long alunoId, String alunoNome, LocalDateTime dataDaAvaliacao,
        double peso, double altura, double imc) {

    public static AvaliacaoResponse de(AvaliacaoFisica avaliacao) {
        return new AvaliacaoResponse(avaliacao.getId(), avaliacao.getAluno().getId(), avaliacao.getAluno().getNome(),
                avaliacao.getDataDaAvaliacao(), avaliacao.getPeso(), avaliacao.getAltura(), avaliacao.imc());
    }
}
