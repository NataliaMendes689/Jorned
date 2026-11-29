package br.com.jorned.poo.banking;

import java.math.BigDecimal;
import java.util.Objects;

public final class SavingsAccount extends BankAccount {

    private final BigDecimal monthlyYieldRate;

    public SavingsAccount(String accountNumber, String ownerName, Money initialBalance, BigDecimal monthlyYieldRate) {
        super(accountNumber, ownerName, initialBalance);
        Objects.requireNonNull(monthlyYieldRate, "Taxa de rendimento obrigatoria");
        if (monthlyYieldRate.compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidAmountException("Taxa de rendimento nao pode ser negativa");
        }
        this.monthlyYieldRate = monthlyYieldRate;
    }

    public Money applyMonthlyInterest() {
        if (!getBalance().isPositive()) {
            return Money.ZERO;
        }
        Money interest = getBalance().percentage(monthlyYieldRate);
        if (interest.isPositive()) {
            applyBalanceChange(Transaction.Type.INTEREST, getBalance().add(interest), interest, "Rendimento mensal");
        }
        return interest;
    }
}
