package br.com.dio.banco;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BancoTest {

    private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-01-15T12:00:00Z"), ZoneOffset.UTC);
    private static final Cliente ANA = new Cliente("Ana Souza", new Cpf("92507985399"));
    private static final Cliente BRUNO = new Cliente("Bruno Lima", new Cpf("12671961812"));

    private Banco banco;
    private ContaCorrente correnteAna;
    private ContaPoupanca poupancaAna;
    private ContaCorrente correnteBruno;

    @BeforeEach
    void abrirContas() {
        banco = new Banco("Banco Digital", 42, RELOGIO);
        correnteAna = banco.abrirContaCorrente(ANA, Dinheiro.de("200.00"));
        poupancaAna = banco.abrirContaPoupanca(ANA);
        correnteBruno = banco.abrirContaCorrente(BRUNO, Dinheiro.ZERO);
        correnteAna.depositar(Dinheiro.de("1000.00"));
    }

    @Test
    void numeraContasPorBancoEAgencia() {
        assertEquals(List.of(1, 2, 3), banco.contas().stream().map(Conta::numero).toList());
        assertEquals(42, correnteBruno.agencia());
        assertEquals(1, new Banco("Outro").abrirContaPoupanca(BRUNO).numero());
        assertEquals("Banco Digital", banco.nome());
    }

    @Test
    void exigeNomeDoBanco() {
        assertThrows(OperacaoInvalidaException.class, () -> new Banco(null, 1, RELOGIO));
        assertThrows(OperacaoInvalidaException.class, () -> new Banco(" "));
    }

    @Test
    void clienteTemNoMaximoUmaContaDeCadaTipo() {
        var erro = assertThrows(OperacaoInvalidaException.class, () -> banco.abrirContaCorrente(ANA, Dinheiro.ZERO));
        assertEquals("cliente já possui Conta Corrente", erro.getMessage());
        assertThrows(OperacaoInvalidaException.class, () -> banco.abrirContaPoupanca(ANA));
        var outroNome = new Cliente("Ana S.", ANA.cpf());
        assertEquals("CPF já cadastrado com outro nome",
                assertThrows(OperacaoInvalidaException.class, () -> banco.abrirContaPoupanca(outroNome)).getMessage());
        assertInstanceOf(ContaPoupanca.class, banco.abrirContaPoupanca(BRUNO));
    }

    @Test
    void transferenciaDebitaECreditaComLancamentosVinculados() {
        banco.transferir(1, 2, Dinheiro.de("300.00"));
        assertEquals(Dinheiro.de("700.00"), correnteAna.saldo());
        assertEquals(Dinheiro.de("300.00"), poupancaAna.saldo());
        assertEquals("Transferência para conta 2", correnteAna.extrato().getLast().descricao());
        assertEquals(Transacao.Tipo.TRANSFERENCIA_RECEBIDA, poupancaAna.extrato().getLast().tipo());
        assertEquals("Transferência da conta 1", poupancaAna.extrato().getLast().descricao());
    }

    @Test
    void transferenciaPodeUsarChequeEspecial() {
        banco.transferir(1, 3, Dinheiro.de("1200.00"));
        assertEquals(Dinheiro.de("-200.00"), correnteAna.saldo());
        assertEquals(Dinheiro.de("1200.00"), correnteBruno.saldo());
    }

    @Test
    void transferenciaRecusadaNaoAlteraNenhumSaldo() {
        assertThrows(SaldoInsuficienteException.class, () -> banco.transferir(1, 3, Dinheiro.de("1200.01")));
        assertThrows(OperacaoInvalidaException.class, () -> banco.transferir(1, 3, Dinheiro.ZERO));
        assertEquals("origem e destino são a mesma conta",
                assertThrows(OperacaoInvalidaException.class, () -> banco.transferir(1, 1, Dinheiro.de("1.00"))).getMessage());
        assertEquals("conta 99 não encontrada",
                assertThrows(OperacaoInvalidaException.class, () -> banco.transferir(1, 99, Dinheiro.de("1.00"))).getMessage());
        assertThrows(OperacaoInvalidaException.class, () -> banco.transferir(99, 1, Dinheiro.de("1.00")));
        assertEquals(Dinheiro.de("1000.00"), correnteAna.saldo());
        assertEquals(1, correnteAna.extrato().size());
        assertEquals(Dinheiro.ZERO, correnteBruno.saldo());
    }

    @Test
    void rendimentoAlcancaSoAsPoupancas() {
        banco.transferir(1, 2, Dinheiro.de("1000.00"));
        assertEquals(Dinheiro.de("5.00"), banco.renderPoupancas(new BigDecimal("0.005")));
        assertEquals(Dinheiro.ZERO, correnteAna.saldo());
        assertEquals(Dinheiro.de("1005.00"), banco.saldoTotal());
    }

    @Test
    void consultasPorCpfENumero() {
        assertEquals(List.of(correnteAna, poupancaAna), banco.contasDe(ANA.cpf()));
        assertEquals(List.of(correnteBruno), banco.contasDe(BRUNO.cpf()));
        assertEquals(correnteBruno, banco.conta(3));
        assertThrows(UnsupportedOperationException.class, () -> banco.contas().clear());
    }

    @Test
    void saldoTotalConsideraContasNegativas() {
        correnteBruno.alterarChequeEspecial(Dinheiro.de("50.00"));
        correnteBruno.sacar(Dinheiro.de("50.00"));
        assertEquals(Dinheiro.de("950.00"), banco.saldoTotal());
    }
}
