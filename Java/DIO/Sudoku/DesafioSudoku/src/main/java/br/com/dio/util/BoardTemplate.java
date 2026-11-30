package br.com.dio.util;

/** Molde de impressão do tabuleiro: 81 marcadores %s preenchidos linha a linha. */
public final class BoardTemplate {

    private static final String ROW = "|%s|%s|%s||%s|%s|%s||%s|%s|%s|%n";
    private static final String THICK = "|===|===|===||===|===|===||===|===|===|%n";
    private static final String THIN = "|---|---|---||---|---|---||---|---|---|%n";

    public static final String BOARD_TEMPLATE = THICK
            + ROW + ROW + ROW + THIN
            + ROW + ROW + ROW + THIN
            + ROW + ROW + ROW + THICK;

    private BoardTemplate() {
    }
}
