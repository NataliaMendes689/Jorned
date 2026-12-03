package br.com.dio.contador;

/** Parâmetros que não formam uma contagem válida; a mensagem é mostrada ao usuário como está. */
public class ParametrosInvalidosException extends Exception {

    private static final long serialVersionUID = 1L;

    public ParametrosInvalidosException(String mensagem) {
        super(mensagem);
    }
}
