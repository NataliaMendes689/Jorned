package br.com.dio.banco;

/** CPF com dígitos verificadores conferidos; aceita com ou sem máscara. */
public record Cpf(String digitos) {

    public Cpf {
        digitos = digitos == null ? "" : digitos.replaceAll("[.\\-\\s]", "");
        if (!digitos.matches("\\d{11}") || digitos.chars().distinct().count() == 1
                || digito(digitos, 9) != digitos.charAt(9) - '0' || digito(digitos, 10) != digitos.charAt(10) - '0') {
            throw new OperacaoInvalidaException("CPF inválido");
        }
    }

    private static int digito(String cpf, int posicao) {
        int soma = 0;
        for (int i = 0; i < posicao; i++) {
            soma += (cpf.charAt(i) - '0') * (posicao + 1 - i);
        }
        int resto = soma * 10 % 11;
        return resto == 10 ? 0 : resto;
    }

    /** Formato mascarado para extratos: só os dígitos centrais ficam visíveis. */
    public String mascarado() {
        return "***." + digitos.substring(3, 6) + "." + digitos.substring(6, 9) + "-**";
    }

    @Override
    public String toString() {
        return mascarado();
    }
}
