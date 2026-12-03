package br.com.dio.contabanco;

import java.text.NumberFormat;
import java.util.Locale;

/** Monta a mensagem oficial do desafio, com o saldo em reais no formato brasileiro (R$ 1.237,48). */
public final class Mensagem {

    private static final Locale PT_BR = Locale.of("pt", "BR");

    private Mensagem() {
    }

    public static String boasVindas(Conta conta) {
        return "Olá %s, obrigado por criar uma conta em nosso banco, sua agência é %s, conta %d e seu saldo %s já está disponível para saque."
                .formatted(conta.nomeCliente(), conta.agencia(), conta.numero(), reais(conta));
    }

    static String reais(Conta conta) {
        // NumberFormat usa espaço não separável entre "R$" e o valor; trocamos por espaço comum.
        return NumberFormat.getCurrencyInstance(PT_BR).format(conta.saldo()).replace(' ', ' ');
    }
}
