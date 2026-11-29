package br.com.jorned.poo.polymorphism;

import br.com.jorned.poo.banking.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.Map;
import java.util.Objects;

public final class CarPriceAnalyzer {

    public record PriceSummary(String model, int minYear, int maxYear, Money minPrice, Money maxPrice, Money averagePrice) {
    }

    public PriceSummary analyze(String model, Map<Integer, Money> yearlyPrices) {
        if (model == null || model.isBlank()) {
            throw new IllegalArgumentException("Modelo obrigatorio");
        }
        Objects.requireNonNull(yearlyPrices, "Mapa de precos obrigatorio");
        if (yearlyPrices.isEmpty()) {
            throw new IllegalArgumentException("Informe ao menos um ano/preco para analise");
        }

        int minYear = yearlyPrices.keySet().stream().min(Integer::compareTo).orElseThrow();
        int maxYear = yearlyPrices.keySet().stream().max(Integer::compareTo).orElseThrow();
        Money minPrice = yearlyPrices.values().stream().min(Comparator.naturalOrder()).orElseThrow();
        Money maxPrice = yearlyPrices.values().stream().max(Comparator.naturalOrder()).orElseThrow();

        BigDecimal total = yearlyPrices.values().stream()
                .map(Money::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal average = total.divide(BigDecimal.valueOf(yearlyPrices.size()), 2, RoundingMode.HALF_EVEN);

        return new PriceSummary(model, minYear, maxYear, minPrice, maxPrice, new Money(average));
    }
}
