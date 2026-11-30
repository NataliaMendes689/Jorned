package br.com.dio.util;

/** Formata o conteúdo de uma célula em três colunas: pista fixa " 4 ", digitado "[4]". */
public final class NumberText {

    private NumberText() {
    }

    public static String format(Integer value, boolean fixed) {
        if (value == null) {
            return "   ";
        }
        return fixed ? " " + value + " " : "[" + value + "]";
    }
}
