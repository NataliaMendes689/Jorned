package br.com.dio.banco;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Quantia em centavos. Inteiros evitam os erros de arredondamento de {@code double}
 * (0,1 + 0,2 != 0,3) que distorcem saldos depois de muitas operações.
 */
public record Dinheiro(long centavos) implements Comparable<Dinheiro> {

    public static final Dinheiro ZERO = new Dinheiro(0);
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    /** Converte "1234.56" (ponto decimal, no máximo duas casas) em dinheiro. */
    public static Dinheiro de(String reais) {
        BigDecimal valor = new BigDecimal(reais);
        if (valor.scale() > 2) {
            throw new OperacaoInvalidaException("valor com mais de duas casas decimais: " + reais);
        }
        return new Dinheiro(valor.movePointRight(2).longValueExact());
    }

    /** Aplica uma taxa (por exemplo 0.005 = 0,5%) arredondando pelo método do banqueiro. */
    public Dinheiro vezes(BigDecimal taxa) {
        return new Dinheiro(BigDecimal.valueOf(centavos).multiply(taxa).setScale(0, RoundingMode.HALF_EVEN).longValueExact());
    }

    public Dinheiro mais(Dinheiro outro) {
        return new Dinheiro(Math.addExact(centavos, outro.centavos));
    }

    public Dinheiro menos(Dinheiro outro) {
        return new Dinheiro(Math.subtractExact(centavos, outro.centavos));
    }

    public Dinheiro negado() {
        return new Dinheiro(Math.negateExact(centavos));
    }

    public boolean positivo() {
        return centavos > 0;
    }

    public boolean negativo() {
        return centavos < 0;
    }

    @Override
    public int compareTo(Dinheiro outro) {
        return Long.compare(centavos, outro.centavos);
    }

    @Override
    public String toString() {
        return NumberFormat.getCurrencyInstance(PT_BR).format(BigDecimal.valueOf(centavos, 2)).replace(' ', ' ');
    }
}
