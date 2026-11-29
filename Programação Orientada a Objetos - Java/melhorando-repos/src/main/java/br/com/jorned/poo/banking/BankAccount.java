package br.com.jorned.poo.banking;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public sealed abstract class BankAccount permits CheckingAccount, SavingsAccount {

    private final String accountNumber;
    private final String ownerName;
    private Money balance;
    private final List<Transaction> statement = new ArrayList<>();

    protected BankAccount(String accountNumber, String ownerName, Money initialBalance) {
        if (accountNumber == null || accountNumber.isBlank()) {
            throw new IllegalArgumentException("Numero da conta e obrigatorio");
        }
        if (ownerName == null || ownerName.isBlank()) {
            throw new IllegalArgumentException("Titular da conta e obrigatorio");
        }
        Objects.requireNonNull(initialBalance, "Saldo inicial nao pode ser nulo");
        if (initialBalance.isNegative()) {
            throw new InvalidAmountException("Saldo inicial nao pode ser negativo");
        }
        this.accountNumber = accountNumber;
        this.ownerName = ownerName;
        this.balance = initialBalance;
        if (initialBalance.isPositive()) {
            record(Transaction.Type.DEPOSIT, initialBalance, "Deposito inicial");
        }
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public Money getBalance() {
        return balance;
    }

    public List<Transaction> getStatement() {
        return List.copyOf(statement);
    }

    public void deposit(Money amount) {
        requirePositive(amount, "Deposito deve ser positivo");
        applyBalanceChange(Transaction.Type.DEPOSIT, balance.add(amount), amount, "Deposito em conta");
    }

    public void withdraw(Money amount) {
        requirePositive(amount, "Saque deve ser positivo");
        if (amount.compareTo(availableLimit()) > 0) {
            throw new InsufficientFundsException("Saldo e limite insuficientes para saque");
        }
        applyBalanceChange(Transaction.Type.WITHDRAWAL, balance.subtract(amount), amount, "Saque em conta");
    }

    public void transferTo(BankAccount destination, Money amount) {
        Objects.requireNonNull(destination, "Conta de destino obrigatoria");
        if (this == destination) {
            throw new IllegalArgumentException("Nao e possivel transferir para a mesma conta");
        }
        requirePositive(amount, "Valor de transferencia deve ser positivo");
        if (amount.compareTo(availableLimit()) > 0) {
            throw new InsufficientFundsException("Saldo insuficiente para transferencia");
        }

        applyBalanceChange(
                Transaction.Type.TRANSFER_OUT,
                balance.subtract(amount),
                amount,
                "Transferencia enviada para " + destination.accountNumber
        );
        destination.applyBalanceChange(
                Transaction.Type.TRANSFER_IN,
                destination.balance.add(amount),
                amount,
                "Transferencia recebida de " + this.accountNumber
        );
    }

    protected Money availableLimit() {
        return balance;
    }

    protected void applyBalanceChange(Transaction.Type type, Money newBalance, Money delta, String description) {
        this.balance = newBalance;
        record(type, delta, description);
    }

    protected static void requirePositive(Money amount, String message) {
        if (amount == null || !amount.isPositive()) {
            throw new InvalidAmountException(message);
        }
    }

    private void record(Transaction.Type type, Money amount, String description) {
        statement.add(new Transaction(type, amount, balance, description, Instant.now()));
    }
}
