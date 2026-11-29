package br.com.jorned.poo.banking;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public record Money(BigDecimal amount) implements Comparable<Money> {

    public static final Money ZERO = Money.of("0.00");

    public Money {
        Objects.requireNonNull(amount, "Valor monetario nao pode ser nulo");
        amount = amount.setScale(2, RoundingMode.HALF_EVEN);
    }

    public static Money of(String value) {
        return new Money(new BigDecimal(value));
    }

    public static Money of(double value) {
        return new Money(BigDecimal.valueOf(value));
    }

    public boolean isPositive() {
        return amount.compareTo(BigDecimal.ZERO) > 0;
    }

    public boolean isNegative() {
        return amount.compareTo(BigDecimal.ZERO) < 0;
    }

    public Money add(Money other) {
        Objects.requireNonNull(other, "Valor para soma nao pode ser nulo");
        return new Money(this.amount.add(other.amount));
    }

    public Money subtract(Money other) {
        Objects.requireNonNull(other, "Valor para subtracao nao pode ser nulo");
        return new Money(this.amount.subtract(other.amount));
    }

    public Money percentage(BigDecimal rate) {
        Objects.requireNonNull(rate, "Taxa nao pode ser nula");
        return new Money(this.amount.multiply(rate));
    }

    @Override
    public int compareTo(Money other) {
        return this.amount.compareTo(other.amount);
    }
}
