package br.com.dio.contabanco;

import java.math.BigDecimal;

/**
 * Converte o texto digitado em cada campo da conta. Cada método aceita o texto
 * cru do terminal e devolve o valor já tipado, ou lança
 * {@link EntradaInvalidaException} explicando o que corrigir.
 */
public final class Campos {

    static final String FORMATO_AGENCIA = "\\d{3,4}-[\\dXx]";

    private Campos() {
    }

    public static int numero(String texto) {
        String limpo = texto.strip();
        if (!limpo.matches("\\d{1,9}")) {
            throw new EntradaInvalidaException("Digite o número da conta só com algarismos, por exemplo 1021.");
        }
        return Integer.parseInt(limpo);
    }

    public static String agencia(String texto) {
        String limpo = texto.strip().toUpperCase();
        if (!limpo.matches(FORMATO_AGENCIA)) {
            throw new EntradaInvalidaException("A agência deve ter o formato 067-8.");
        }
        return limpo;
    }

    public static String nome(String texto) {
        String limpo = texto.strip().replaceAll("\\s+", " ");
        if (limpo.isEmpty()) {
            throw new EntradaInvalidaException("O nome do cliente não pode ficar vazio.");
        }
        return limpo;
    }

    /**
     * Aceita ponto ou vírgula como separador decimal ({@code 237.48} ou {@code 237,48}),
     * com no máximo duas casas. Separador de milhar é recusado, porque {@code 1.234}
     * é ambíguo: mil duzentos e trinta e quatro ou um real e vinte e três centavos?
     */
    public static BigDecimal saldo(String texto) {
        String limpo = texto.strip().replace("R$", "").strip();
        if (!limpo.matches("\\d+([.,]\\d{1,2})?")) {
            throw new EntradaInvalidaException(
                    "Digite o saldo com até duas casas decimais e sem separador de milhar, por exemplo 237.48 ou 237,48.");
        }
        return new BigDecimal(limpo.replace(',', '.'));
    }
}
