package br.com.dio.banco;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ContaTest {

    private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-01-15T13:30:00Z"), ZoneId.of("America/Sao_Paulo"));
    private static final Cliente ANA = new Cliente("Ana Souza", new Cpf("92507985399"));

    private ContaCorrente corrente;
    private ContaPoupanca poupanca;

    @BeforeEach
    void abrirContas() {
        corrente = new ContaCorrente(1, 10, ANA, RELOGIO, Dinheiro.de("100.00"));
        poupanca = new ContaPoupanca(1, 11, ANA, RELOGIO);
    }

    @Test
    void depositoESaqueGeramLancamentosComSaldoApos() {
        corrente.depositar(Dinheiro.de("50.00"));
        corrente.sacar(Dinheiro.de("20.00"));
        assertEquals(Dinheiro.de("30.00"), corrente.saldo());
        assertEquals(List.of(
                new Transacao(RELOGIO.instant(), Transacao.Tipo.DEPOSITO, Dinheiro.de("50.00"), Dinheiro.de("50.00"), "Depósito"),
                new Transacao(RELOGIO.instant(), Transacao.Tipo.SAQUE, Dinheiro.de("-20.00"), Dinheiro.de("30.00"), "Saque")),
                corrente.extrato());
        assertEquals(1, corrente.agencia());
        assertEquals(10, corrente.numero());
        assertEquals(ANA, corrente.titular());
    }

    @Test
    void valoresNaoPositivosSaoRecusados() {
        var erro = assertThrows(OperacaoInvalidaException.class, () -> corrente.depositar(Dinheiro.ZERO));
        assertEquals("o valor deve ser maior que zero (recebido R$ 0,00)", erro.getMessage());
        assertThrows(OperacaoInvalidaException.class, () -> poupanca.sacar(new Dinheiro(-1)));
        assertTrue(corrente.extrato().isEmpty());
    }

    @Test
    void correnteUsaChequeEspecialAteOLimite() {
        corrente.sacar(Dinheiro.de("100.00"));
        assertEquals(Dinheiro.de("-100.00"), corrente.saldo());
        assertEquals(Dinheiro.ZERO, corrente.disponivel());
        var erro = assertThrows(SaldoInsuficienteException.class, () -> corrente.sacar(Dinheiro.de("0.01")));
        assertEquals("saldo insuficiente: solicitado R$ 0,01, disponível R$ 0,00", erro.getMessage());
        assertEquals(1, corrente.extrato().size());
    }

    @Test
    void poupancaNuncaFicaNegativa() {
        poupanca.depositar(Dinheiro.de("10.00"));
        assertThrows(SaldoInsuficienteException.class, () -> poupanca.sacar(Dinheiro.de("10.01")));
        assertEquals(Dinheiro.de("10.00"), poupanca.disponivel());
    }

    @Test
    void chequeEspecialValidaNovoLimiteContraOUsado() {
        assertThrows(OperacaoInvalidaException.class, () -> new ContaCorrente(1, 1, ANA, RELOGIO, new Dinheiro(-1)));
        assertThrows(OperacaoInvalidaException.class, () -> corrente.alterarChequeEspecial(new Dinheiro(-1)));
        corrente.alterarChequeEspecial(Dinheiro.ZERO);
        corrente.alterarChequeEspecial(Dinheiro.de("100.00"));
        corrente.sacar(Dinheiro.de("60.00"));
        var erro = assertThrows(OperacaoInvalidaException.class, () -> corrente.alterarChequeEspecial(Dinheiro.de("59.99")));
        assertEquals("o novo limite R$ 59,99 é menor que o valor já utilizado R$ 60,00", erro.getMessage());
        corrente.alterarChequeEspecial(Dinheiro.de("60.00"));
        assertEquals(Dinheiro.ZERO, corrente.disponivel());
    }

    @Test
    void tarifaRespeitaODisponivel() {
        corrente.cobrarTarifa(Dinheiro.de("12.90"), "Tarifa mensal");
        assertEquals(Transacao.Tipo.TARIFA, corrente.extrato().getFirst().tipo());
        assertThrows(SaldoInsuficienteException.class, () -> corrente.cobrarTarifa(Dinheiro.de("90.00"), "Outra"));
        assertThrows(OperacaoInvalidaException.class, () -> corrente.cobrarTarifa(Dinheiro.ZERO, "Zero"));
    }

    @Test
    void poupancaRendeSobreOSaldoPositivo() {
        assertEquals(Dinheiro.ZERO, poupanca.render(new BigDecimal("0.005")));
        assertTrue(poupanca.extrato().isEmpty());
        poupanca.depositar(Dinheiro.de("1000.00"));
        assertEquals(Dinheiro.de("5.00"), poupanca.render(new BigDecimal("0.005")));
        assertEquals(Dinheiro.de("1005.00"), poupanca.saldo());
        assertEquals(Transacao.Tipo.RENDIMENTO, poupanca.extrato().getLast().tipo());
        var erro = assertThrows(OperacaoInvalidaException.class, () -> poupanca.render(new BigDecimal("-0.01")));
        assertEquals("a taxa de rendimento não pode ser negativa", erro.getMessage());
    }

    @Test
    void extratoFormatadoMascaraOCpfENaoPodeSerAlterado() {
        corrente.depositar(Dinheiro.de("1500.00"));
        String extrato = corrente.extratoFormatado();
        assertTrue(extrato.startsWith("=== Extrato Conta Corrente ===\nTitular: Ana Souza (CPF ***.079.853-**)"), extrato);
        assertTrue(extrato.contains("Agência 0001 | Conta 000010"), extrato);
        assertTrue(extrato.contains("15/01/2026 10:30  Depósito"), extrato);
        assertTrue(extrato.contains("Saldo: R$ 1.500,00 | Disponível: R$ 1.600,00"), extrato);
        assertTrue(poupanca.extratoFormatado().startsWith("=== Extrato Conta Poupança ==="));
        assertThrows(UnsupportedOperationException.class, () -> corrente.extrato().clear());
    }
}
