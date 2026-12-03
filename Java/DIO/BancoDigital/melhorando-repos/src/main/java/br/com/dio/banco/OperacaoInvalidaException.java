package br.com.dio.banco;

/** Operação recusada por regra de negócio; o estado das contas não é alterado. */
public class OperacaoInvalidaException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public OperacaoInvalidaException(String mensagem) {
        super(mensagem);
    }
}
