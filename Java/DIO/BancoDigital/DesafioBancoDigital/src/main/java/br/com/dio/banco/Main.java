package br.com.dio.banco;

/** Cenário do desafio: um cliente com conta corrente e poupança, depósito e transferência. */
public class Main {

    public static void main(String[] args) {
        Cliente ana = new Cliente();
        ana.setNome("Ana");

        Conta cc = new ContaCorrente(ana);
        Conta poupanca = new ContaPoupanca(ana);

        Banco banco = new Banco();
        banco.setNome("Banco Digital");
        banco.getContas().add(cc);
        banco.getContas().add(poupanca);

        cc.depositar(100);
        cc.transferir(100, poupanca);

        System.out.println("Banco: " + banco.getNome() + " (" + banco.getContas().size() + " contas)");
        cc.imprimirExtrato();
        poupanca.imprimirExtrato();
    }
}
