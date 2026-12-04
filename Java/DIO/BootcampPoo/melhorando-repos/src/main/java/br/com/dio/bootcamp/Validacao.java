package br.com.dio.bootcamp;

/**
 * Validações de entrada compartilhadas pelo domínio.
 */
final class Validacao {

    private Validacao() {
    }

    static String texto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(campo + " é obrigatório");
        }
        return valor.strip();
    }

    static int faixa(int valor, int minimo, int maximo, String campo) {
        if (valor < minimo || valor > maximo) {
            throw new IllegalArgumentException(
                    "%s deve estar entre %d e %d, recebido %d".formatted(campo, minimo, maximo, valor));
        }
        return valor;
    }

    static <T> T obrigatorio(T valor, String campo) {
        if (valor == null) {
            throw new IllegalArgumentException(campo + " é obrigatório");
        }
        return valor;
    }
}
