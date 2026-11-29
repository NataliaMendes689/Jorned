package br.com.jorned.poo.banking;

import java.util.Objects;

public final class CheckingAccount extends BankAccount {

    private final Money monthlyFee;
    private final Money overdraftLimit;

    public CheckingAccount(String accountNumber, String ownerName, Money initialBalance, Money monthlyFee, Money overdraftLimit) {
        super(accountNumber, ownerName, initialBalance);
        Objects.requireNonNull(monthlyFee, "Tarifa mensal obrigatoria");
        Objects.requireNonNull(overdraftLimit, "Limite de cheque especial obrigatorio");
        if (monthlyFee.isNegative() || overdraftLimit.isNegative()) {
            throw new InvalidAmountException("Tarifa e cheque especial nao podem ser negativos");
        }
        this.monthlyFee = monthlyFee;
        this.overdraftLimit = overdraftLimit;
    }

    public Money getMonthlyFee() {
        return monthlyFee;
    }

    public Money getOverdraftLimit() {
        return overdraftLimit;
    }

    @Override
    protected Money availableLimit() {
        return getBalance().add(overdraftLimit);
    }

    public void chargeMonthlyFee() {
        if (!monthlyFee.isPositive()) {
            return;
        }
        if (monthlyFee.compareTo(availableLimit()) > 0) {
            throw new InsufficientFundsException("Limite insuficiente para cobrar tarifa mensal");
        }
        applyBalanceChange(Transaction.Type.FEE, getBalance().subtract(monthlyFee), monthlyFee, "Tarifa mensal");
    }
}
