package br.com.dio.contabanco;

/** Valor digitado ou passado por argumento que não respeita a regra do campo; a mensagem vai direto ao usuário. */
public class EntradaInvalidaException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public EntradaInvalidaException(String mensagem) {
        super(mensagem);
    }
}
