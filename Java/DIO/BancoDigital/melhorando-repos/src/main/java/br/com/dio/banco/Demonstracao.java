package br.com.dio.banco;

import java.math.BigDecimal;

/** Roteiro de uso no console: abertura, operações, regras recusadas e extratos. */
public final class Demonstracao {

    private Demonstracao() {
    }

    public static void main(String[] args) {
        Banco banco = new Banco("Banco Digital");
        Cliente ana = new Cliente("Ana Souza", new Cpf("925.079.853-99"));
        Cliente bruno = new Cliente("Bruno Lima", new Cpf("126.719.618-12"));

        ContaCorrente correnteAna = banco.abrirContaCorrente(ana, Dinheiro.de("200.00"));
        ContaPoupanca poupancaAna = banco.abrirContaPoupanca(ana);
        ContaCorrente correnteBruno = banco.abrirContaCorrente(bruno, Dinheiro.ZERO);

        correnteAna.depositar(Dinheiro.de("1500.00"));
        banco.transferir(correnteAna.numero(), poupancaAna.numero(), Dinheiro.de("1000.00"));
        banco.transferir(correnteAna.numero(), correnteBruno.numero(), Dinheiro.de("650.00"));
        correnteAna.cobrarTarifa(Dinheiro.de("12.90"), "Tarifa mensal");
        banco.renderPoupancas(new BigDecimal("0.005"));

        try {
            banco.transferir(correnteBruno.numero(), poupancaAna.numero(), Dinheiro.de("700.00"));
        } catch (OperacaoInvalidaException recusada) {
            System.out.println("Recusada: " + recusada.getMessage());
        }

        banco.contas().forEach(conta -> System.out.println(conta.extratoFormatado()));
        System.out.println("Saldo total sob custódia: " + banco.saldoTotal());
    }
}
