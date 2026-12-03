package br.com.dio.banco;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Agregado que abre contas e executa transferências. A numeração é por instância (não estática),
 * e cada transferência é validada por completo antes de qualquer lançamento.
 */
public final class Banco {

    private final String nome;
    private final int agencia;
    private final Clock relogio;
    private final Map<Integer, Conta> contas = new LinkedHashMap<>();
    private int proximoNumero = 1;

    public Banco(String nome, int agencia, Clock relogio) {
        if (nome == null || nome.isBlank()) {
            throw new OperacaoInvalidaException("nome do banco é obrigatório");
        }
        this.nome = nome;
        this.agencia = agencia;
        this.relogio = relogio;
    }

    public Banco(String nome) {
        this(nome, 1, Clock.systemDefaultZone());
    }

    public String nome() {
        return nome;
    }

    /** Abre uma conta corrente; cada cliente pode ter uma de cada tipo. */
    public ContaCorrente abrirContaCorrente(Cliente titular, Dinheiro chequeEspecial) {
        exigirNovoProduto(titular, ContaCorrente.class);
        return registrar(new ContaCorrente(agencia, proximoNumero++, titular, relogio, chequeEspecial));
    }

    public ContaPoupanca abrirContaPoupanca(Cliente titular) {
        exigirNovoProduto(titular, ContaPoupanca.class);
        return registrar(new ContaPoupanca(agencia, proximoNumero++, titular, relogio));
    }

    private void exigirNovoProduto(Cliente titular, Class<? extends Conta> tipo) {
        for (Conta conta : contas.values()) {
            if (!conta.titular().cpf().equals(titular.cpf())) {
                continue;
            }
            if (!conta.titular().nome().equals(titular.nome())) {
                throw new OperacaoInvalidaException("CPF já cadastrado com outro nome");
            }
            if (tipo.isInstance(conta)) {
                throw new OperacaoInvalidaException("cliente já possui " + conta.tipo());
            }
        }
    }

    private <C extends Conta> C registrar(C conta) {
        contas.put(conta.numero(), conta);
        return conta;
    }

    public Conta conta(int numero) {
        Conta conta = contas.get(numero);
        if (conta == null) {
            throw new OperacaoInvalidaException("conta " + numero + " não encontrada");
        }
        return conta;
    }

    /** Transfere entre contas do banco; se qualquer validação falhar, nenhum saldo muda. */
    public void transferir(int origem, int destino, Dinheiro valor) {
        if (origem == destino) {
            throw new OperacaoInvalidaException("origem e destino são a mesma conta");
        }
        Conta de = conta(origem);
        Conta para = conta(destino);
        Conta.exigirPositivo(valor);
        de.exigirDisponivel(valor);
        de.lancar(Transacao.Tipo.TRANSFERENCIA_ENVIADA, valor.negado(), "Transferência para conta " + destino);
        para.lancar(Transacao.Tipo.TRANSFERENCIA_RECEBIDA, valor, "Transferência da conta " + origem);
    }

    /** Credita o rendimento em todas as poupanças; o switch é exaustivo porque Conta é selada. */
    public Dinheiro renderPoupancas(BigDecimal taxa) {
        Dinheiro total = Dinheiro.ZERO;
        for (Conta conta : contas.values()) {
            total = total.mais(switch (conta) {
                case ContaPoupanca poupanca -> poupanca.render(taxa);
                case ContaCorrente corrente -> Dinheiro.ZERO;
            });
        }
        return total;
    }

    public List<Conta> contasDe(Cpf cpf) {
        return contas.values().stream().filter(c -> c.titular().cpf().equals(cpf)).toList();
    }

    public List<Conta> contas() {
        return List.copyOf(contas.values());
    }

    /** Soma dos saldos de todas as contas (negativos incluídos). */
    public Dinheiro saldoTotal() {
        return contas.values().stream().map(Conta::saldo).reduce(Dinheiro.ZERO, Dinheiro::mais);
    }
}
