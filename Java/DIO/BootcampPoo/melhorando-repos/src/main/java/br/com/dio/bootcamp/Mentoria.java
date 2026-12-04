package br.com.dio.bootcamp;

import java.time.LocalDate;

/**
 * Mentoria ao vivo em uma data marcada: vale {@code XP_PADRAO + 20}, soma 2 horas e só pode ser
 * concluída a partir do dia em que acontece.
 */
public final class Mentoria extends Conteudo {

    /** Bônus de XP pela participação ao vivo. */
    public static final int BONUS_AO_VIVO = 20;

    /** Duração fixa de uma mentoria, em horas. */
    public static final int DURACAO_HORAS = 2;

    private final LocalDate data;

    public Mentoria(String titulo, String descricao, LocalDate data) {
        super(titulo, descricao);
        this.data = Validacao.obrigatorio(data, "Data da mentoria");
    }

    public LocalDate data() {
        return data;
    }

    @Override
    public int xp() {
        return XP_PADRAO + BONUS_AO_VIVO;
    }

    @Override
    public int horas() {
        return DURACAO_HORAS;
    }

    @Override
    public boolean disponivelEm(LocalDate dia) {
        return !dia.isBefore(data);
    }
}
