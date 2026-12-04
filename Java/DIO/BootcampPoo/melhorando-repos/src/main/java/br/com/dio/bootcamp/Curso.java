package br.com.dio.bootcamp;

/**
 * Curso gravado: vale {@code XP_PADRAO} por hora de carga horária (de 1 a 200 horas).
 */
public final class Curso extends Conteudo {

    private final int cargaHoraria;

    public Curso(String titulo, String descricao, int cargaHoraria) {
        super(titulo, descricao);
        this.cargaHoraria = Validacao.faixa(cargaHoraria, 1, 200, "Carga horária");
    }

    public int cargaHoraria() {
        return cargaHoraria;
    }

    @Override
    public int xp() {
        return XP_PADRAO * cargaHoraria;
    }

    @Override
    public int horas() {
        return cargaHoraria;
    }
}
