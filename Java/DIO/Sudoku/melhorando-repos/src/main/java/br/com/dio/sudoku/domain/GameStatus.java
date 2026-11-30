package br.com.dio.sudoku.domain;

/** Progresso do jogo, independente da existência de conflitos. */
public enum GameStatus {
    NOT_STARTED("não iniciado"),
    IN_PROGRESS("incompleto"),
    COMPLETE("completo");

    private final String label;

    GameStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
