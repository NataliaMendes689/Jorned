package br.com.dio.banco;

import java.time.Clock;

/** Conta de movimentação com cheque especial e cobrança de tarifas. */
public final class ContaCorrente extends Conta {

    private Dinheiro chequeEspecial;

    ContaCorrente(int agencia, int numero, Cliente titular, Clock relogio, Dinheiro chequeEspecial) {
        super(agencia, numero, titular, relogio);
        this.chequeEspecial = validarLimite(chequeEspecial);
    }

    @Override
    protected Dinheiro limite() {
        return chequeEspecial;
    }

    @Override
    public String tipo() {
        return "Conta Corrente";
    }

    /** O novo limite não pode ser menor que o cheque especial já utilizado. */
    public void alterarChequeEspecial(Dinheiro novoLimite) {
        validarLimite(novoLimite);
        if (saldo().negativo() && novoLimite.compareTo(saldo().negado()) < 0) {
            throw new OperacaoInvalidaException("o novo limite " + novoLimite + " é menor que o valor já utilizado " + saldo().negado());
        }
        chequeEspecial = novoLimite;
    }

    public void cobrarTarifa(Dinheiro valor, String descricao) {
        exigirPositivo(valor);
        exigirDisponivel(valor);
        lancar(Transacao.Tipo.TARIFA, valor.negado(), descricao);
    }

    private static Dinheiro validarLimite(Dinheiro limite) {
        if (limite.negativo()) {
            throw new OperacaoInvalidaException("o cheque especial não pode ser negativo");
        }
        return limite;
    }
}
