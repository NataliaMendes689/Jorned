package br.com.dio.bootcamp;

/**
 * Linha do ranking de um bootcamp. Devs com o mesmo XP dividem a posição (1, 1, 3...).
 */
public record PosicaoRanking(int posicao, Dev dev, int xp, int percentual) {

    public String linha() {
        return "%dº %-16s %4d XP  %3d%%".formatted(posicao, dev.nome(), xp, percentual);
    }
}
