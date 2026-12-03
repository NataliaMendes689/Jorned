package br.com.dio.banco;

import java.math.BigDecimal;
import java.time.Clock;

/** Conta de reserva: nunca fica negativa e rende sobre o saldo positivo. */
public final class ContaPoupanca extends Conta {

    ContaPoupanca(int agencia, int numero, Cliente titular, Clock relogio) {
        super(agencia, numero, titular, relogio);
    }

    @Override
    protected Dinheiro limite() {
        return Dinheiro.ZERO;
    }

    @Override
    public String tipo() {
        return "Conta Poupança";
    }

    /**
     * Credita o rendimento do período; sem lançamento quando o valor arredonda para zero.
     * @param taxa taxa do período, por exemplo {@code 0.005} para 0,5%
     * @return valor creditado
     */
    public Dinheiro render(BigDecimal taxa) {
        if (taxa.signum() < 0) {
            throw new OperacaoInvalidaException("a taxa de rendimento não pode ser negativa");
        }
        Dinheiro rendimento = saldo().vezes(taxa);
        if (rendimento.positivo()) {
            lancar(Transacao.Tipo.RENDIMENTO, rendimento, "Rendimento");
        }
        return rendimento;
    }
}
