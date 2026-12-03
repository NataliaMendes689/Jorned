package br.com.dio.banco;

/** Saque ou transferência acima do disponível (saldo mais limite, quando houver). */
public class SaldoInsuficienteException extends OperacaoInvalidaException {

    private static final long serialVersionUID = 1L;

    public SaldoInsuficienteException(Dinheiro solicitado, Dinheiro disponivel) {
        super("saldo insuficiente: solicitado " + solicitado + ", disponível " + disponivel);
    }
}
