package br.com.dio.bootcamp;

import java.time.LocalDate;

/**
 * Conteúdo de um bootcamp. A hierarquia é selada: só {@link Curso}, {@link Mentoria} e
 * {@link DesafioDeProjeto} existem, e cada um define seu XP, suas horas e quando pode ser concluído.
 * Conteúdos são entidades imutáveis com igualdade por identidade.
 */
public abstract sealed class Conteudo permits Curso, Mentoria, DesafioDeProjeto {

    /** XP base usado pelas regras de cada tipo de conteúdo. */
    public static final int XP_PADRAO = 10;

    private final String titulo;
    private final String descricao;

    protected Conteudo(String titulo, String descricao) {
        this.titulo = Validacao.texto(titulo, "Título");
        this.descricao = Validacao.texto(descricao, "Descrição");
    }

    public final String titulo() {
        return titulo;
    }

    public final String descricao() {
        return descricao;
    }

    /** XP ganho ao concluir o conteúdo. */
    public abstract int xp();

    /** Horas que o conteúdo soma ao certificado. */
    public abstract int horas();

    /** Indica se o conteúdo já pode ser concluído na data informada. */
    public boolean disponivelEm(LocalDate data) {
        return true;
    }

    /** Resumo legível, escolhido por pattern matching exaustivo sobre a hierarquia selada. */
    public final String resumo() {
        return switch (this) {
            case Curso curso -> "Curso '%s' (%dh, %d XP)".formatted(titulo, curso.cargaHoraria(), xp());
            case Mentoria mentoria -> "Mentoria '%s' em %s (%d XP)"
                    .formatted(titulo, Formatos.data(mentoria.data()), xp());
            case DesafioDeProjeto desafio -> "Desafio de projeto '%s' (%s, %d XP)"
                    .formatted(titulo, desafio.dificuldade().rotulo(), xp());
        };
    }

    @Override
    public String toString() {
        return resumo();
    }
}
