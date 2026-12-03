package br.com.dio.contador;

/** Converte o texto digitado em inteiro, com uma mensagem que diz o que estava errado. */
public final class Parametros {

    private Parametros() {
    }

    public static int inteiro(String nome, String texto) throws ParametrosInvalidosException {
        String limpo = texto.strip();
        if (limpo.isEmpty()) {
            throw new ParametrosInvalidosException("O " + nome + " parâmetro não pode ficar vazio");
        }
        try {
            return Integer.parseInt(limpo);
        } catch (NumberFormatException e) {
            throw new ParametrosInvalidosException(
                    "O " + nome + " parâmetro deve ser um número inteiro, mas foi \"" + limpo + "\"");
        }
    }
}
