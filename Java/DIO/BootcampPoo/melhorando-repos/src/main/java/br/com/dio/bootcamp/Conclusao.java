package br.com.dio.bootcamp;

import java.time.LocalDate;

/**
 * Registro imutável de um conteúdo concluído e do dia da conclusão.
 */
public record Conclusao(Conteudo conteudo, LocalDate data) {

    public Conclusao {
        Validacao.obrigatorio(conteudo, "Conteúdo");
        Validacao.obrigatorio(data, "Data");
    }
}
