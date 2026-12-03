package br.com.dio.banco;

import java.time.Instant;

/** Lançamento imutável do extrato: valor com sinal e o saldo logo após a operação. */
public record Transacao(Instant instante, Tipo tipo, Dinheiro valor, Dinheiro saldoApos, String descricao) {

    /** Natureza do lançamento; o sinal do valor indica crédito (+) ou débito (-). */
    public enum Tipo { DEPOSITO, SAQUE, TRANSFERENCIA_ENVIADA, TRANSFERENCIA_RECEBIDA, RENDIMENTO, TARIFA }
}
