package br.com.dio.model;

/** Célula do tabuleiro: valor esperado (gabarito), valor atual e indicação de pista fixa. */
public class Space {

    private Integer current;
    private final int expected;
    private final boolean fixed;

    public Space(int expected, boolean fixed) {
        this.expected = expected;
        this.fixed = fixed;
        if (fixed) {
            this.current = expected;
        }
    }

    public Integer getCurrent() {
        return current;
    }

    public void setCurrent(Integer current) {
        if (fixed) {
            return;
        }
        this.current = current;
    }

    public void clearSpace() {
        setCurrent(null);
    }

    public int getExpected() {
        return expected;
    }

    public boolean isFixed() {
        return fixed;
    }
}
