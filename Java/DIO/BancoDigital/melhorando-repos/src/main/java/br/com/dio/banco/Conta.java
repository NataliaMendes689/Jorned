package br.com.dio.banco;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Base selada das contas. Depósito, saque e lançamentos são {@code final}: as subclasses só
 * decidem o {@link #limite()} além do saldo (método template), então nenhuma variação pode
 * alterar o saldo sem gerar um lançamento no extrato.
 */
public abstract sealed class Conta permits ContaCorrente, ContaPoupanca {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final int agencia;
    private final int numero;
    private final Cliente titular;
    private final Clock relogio;
    private final List<Transacao> lancamentos = new ArrayList<>();
    private Dinheiro saldo = Dinheiro.ZERO;

    Conta(int agencia, int numero, Cliente titular, Clock relogio) {
        this.agencia = agencia;
        this.numero = numero;
        this.titular = titular;
        this.relogio = relogio;
    }

    /** Quanto a conta pode ficar abaixo de zero. */
    protected abstract Dinheiro limite();

    /** Nome do produto exibido no extrato. */
    public abstract String tipo();

    public final void depositar(Dinheiro valor) {
        exigirPositivo(valor);
        lancar(Transacao.Tipo.DEPOSITO, valor, "Depósito");
    }

    public final void sacar(Dinheiro valor) {
        exigirPositivo(valor);
        exigirDisponivel(valor);
        lancar(Transacao.Tipo.SAQUE, valor.negado(), "Saque");
    }

    /** Saldo mais o limite: o máximo que pode sair da conta agora. */
    public final Dinheiro disponivel() {
        return saldo.mais(limite());
    }

    final void exigirDisponivel(Dinheiro valor) {
        if (valor.compareTo(disponivel()) > 0) {
            throw new SaldoInsuficienteException(valor, disponivel());
        }
    }

    final void lancar(Transacao.Tipo tipo, Dinheiro valorComSinal, String descricao) {
        saldo = saldo.mais(valorComSinal);
        lancamentos.add(new Transacao(relogio.instant(), tipo, valorComSinal, saldo, descricao));
    }

    static void exigirPositivo(Dinheiro valor) {
        if (!valor.positivo()) {
            throw new OperacaoInvalidaException("o valor deve ser maior que zero (recebido " + valor + ")");
        }
    }

    public final int agencia() {
        return agencia;
    }

    public final int numero() {
        return numero;
    }

    public final Cliente titular() {
        return titular;
    }

    public final Dinheiro saldo() {
        return saldo;
    }

    /** Lançamentos em ordem cronológica, somente leitura. */
    public final List<Transacao> extrato() {
        return List.copyOf(lancamentos);
    }

    /** Extrato pronto para exibição, com o CPF mascarado. */
    public final String extratoFormatado() {
        StringBuilder texto = new StringBuilder()
                .append("=== Extrato ").append(tipo()).append(" ===\n")
                .append(String.format("Titular: %s (CPF %s)%n", titular.nome(), titular.cpf().mascarado()))
                .append(String.format("Agência %04d | Conta %06d%n", agencia, numero));
        for (Transacao t : lancamentos) {
            texto.append(String.format("%s  %-30s %14s  saldo %14s%n",
                    DATA.format(t.instante().atZone(relogio.getZone())), t.descricao(), t.valor(), t.saldoApos()));
        }
        return texto.append(String.format("Saldo: %s | Disponível: %s%n", saldo, disponivel())).toString();
    }
}
