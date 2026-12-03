package br.com.dio.iphone;

/** Operação que o estado atual do aparelho não permite; a mensagem diz o motivo. */
public class OperacaoInvalidaException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public OperacaoInvalidaException(String mensagem) {
        super(mensagem);
    }
}
