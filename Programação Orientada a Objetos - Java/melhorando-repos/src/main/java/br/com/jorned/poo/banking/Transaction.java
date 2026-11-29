package br.com.jorned.poo.banking;

import java.time.Instant;
import java.util.Objects;

public record Transaction(Type type, Money amount, Money balanceAfter, String description, Instant timestamp) {

    public enum Type {
        DEPOSIT,
        WITHDRAWAL,
        TRANSFER_OUT,
        TRANSFER_IN,
        FEE,
        INTEREST
    }

    public Transaction {
        Objects.requireNonNull(type, "Tipo de transacao obrigatorio");
        Objects.requireNonNull(amount, "Valor obrigatorio");
        Objects.requireNonNull(balanceAfter, "Saldo resultante obrigatorio");
        Objects.requireNonNull(timestamp, "Timestamp obrigatorio");
    }
}
