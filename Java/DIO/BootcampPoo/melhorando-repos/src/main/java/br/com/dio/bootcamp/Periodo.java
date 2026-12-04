package br.com.dio.bootcamp;

import java.time.LocalDate;

/**
 * Intervalo fechado de datas, com início não posterior ao fim.
 */
public record Periodo(LocalDate inicio, LocalDate fim) {

    public Periodo {
        Validacao.obrigatorio(inicio, "Início");
        Validacao.obrigatorio(fim, "Fim");
        if (fim.isBefore(inicio)) {
            throw new IllegalArgumentException("O fim (%s) não pode ser anterior ao início (%s)"
                    .formatted(Formatos.data(fim), Formatos.data(inicio)));
        }
    }

    public boolean contem(LocalDate data) {
        return !data.isBefore(inicio) && !data.isAfter(fim);
    }

    @Override
    public String toString() {
        return Formatos.data(inicio) + " a " + Formatos.data(fim);
    }
}
