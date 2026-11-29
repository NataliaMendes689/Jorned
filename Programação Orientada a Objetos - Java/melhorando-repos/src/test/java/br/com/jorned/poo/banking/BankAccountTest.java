package br.com.jorned.poo.banking;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BankAccountTest {

    @Test
    void deveExecutarDepositoSaqueChequeEspecialETarifaEmContaCorrente() {
        CheckingAccount conta = new CheckingAccount(
                "0001-9",
                "Natalia",
                Money.of("100.00"),
                Money.of("15.00"),
                Money.of("50.00")
        );

        conta.deposit(Money.of("40.00"));
        conta.withdraw(Money.of("160.00")); // Usa cheque especial: saldo = -20.00
        assertEquals(Money.of("-20.00"), conta.getBalance());

        conta.chargeMonthlyFee(); // saldo = -35.00 (ainda dentro do limite de -50.00)
        assertEquals(Money.of("-35.00"), conta.getBalance());
        assertThrows(InsufficientFundsException.class, () -> conta.withdraw(Money.of("20.00")));
    }

    @Test
    void deveTransferirEntreContasERegistrarExtratoImutavel() {
        CheckingAccount origem = new CheckingAccount(
                "100-1", "Origem", Money.of("500.00"), Money.ZERO, Money.ZERO
        );
        SavingsAccount destino = new SavingsAccount(
                "200-1", "Destino", Money.of("100.00"), new BigDecimal("0.01")
        );

        origem.transferTo(destino, Money.of("200.00"));
        assertEquals(Money.of("300.00"), origem.getBalance());
        assertEquals(Money.of("300.00"), destino.getBalance());

        Money rendimento = destino.applyMonthlyInterest();
        assertEquals(Money.of("3.00"), rendimento);
        assertEquals(Money.of("303.00"), destino.getBalance());

        assertThrows(UnsupportedOperationException.class, () -> origem.getStatement().clear());
        assertThrows(InvalidAmountException.class, () -> origem.deposit(Money.ZERO));
    }
}
