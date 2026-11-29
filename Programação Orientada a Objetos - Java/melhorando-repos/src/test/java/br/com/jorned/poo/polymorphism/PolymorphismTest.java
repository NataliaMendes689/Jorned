package br.com.jorned.poo.polymorphism;

import br.com.jorned.poo.banking.Money;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PolymorphismTest {

    @Test
    void deveAplicarPolimorfismoSeladoEmAnimais() {
        List<Animal> animais = List.of(new Dog("Rex"), new Cat("Mimi"));
        List<String> sons = animais.stream().map(Animal::makeSound).toList();
        assertEquals(List.of("Au au!", "Miau!"), sons);
    }

    @Test
    void deveAnalisarPrecosAnuaisDeCarro() {
        CarPriceAnalyzer analyzer = new CarPriceAnalyzer();
        CarPriceAnalyzer.PriceSummary summary = analyzer.analyze(
                "Sedan X",
                Map.of(
                        2022, Money.of("75000.00"),
                        2023, Money.of("82000.00"),
                        2024, Money.of("89000.00")
                )
        );

        assertEquals("Sedan X", summary.model());
        assertEquals(2022, summary.minYear());
        assertEquals(2024, summary.maxYear());
        assertEquals(Money.of("75000.00"), summary.minPrice());
        assertEquals(Money.of("89000.00"), summary.maxPrice());
        assertEquals(Money.of("82000.00"), summary.averagePrice());
    }
}
