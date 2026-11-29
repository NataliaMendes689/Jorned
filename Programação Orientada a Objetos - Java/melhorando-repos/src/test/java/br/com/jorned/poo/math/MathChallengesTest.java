package br.com.jorned.poo.math;

import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MathChallengesTest {

    @Test
    void deveVerificarPrimosGerarCrivoEProximoPrimo() {
        assertFalse(PrimeEngine.isPrime(1));
        assertTrue(PrimeEngine.isPrime(2));
        assertTrue(PrimeEngine.isPrime(97));
        assertFalse(PrimeEngine.isPrime(100));

        assertEquals(List.of(2, 3, 5, 7, 11, 13, 17, 19, 23, 29), PrimeEngine.sieveUpTo(30));
        assertEquals(101, PrimeEngine.nextPrimeAfter(97));
    }

    @Test
    void deveCalcularFatorialTemperaturasEAreaComPatternMatching() {
        assertEquals(BigInteger.valueOf(3628800), MathChallenges.factorial(10));
        assertEquals(new BigInteger("15511210043330985984000000"), MathChallenges.factorial(25));

        double fahrenheit = MathChallenges.convertTemperature(
                100.0,
                MathChallenges.TemperatureUnit.CELSIUS,
                MathChallenges.TemperatureUnit.FAHRENHEIT
        );
        assertEquals(212.0, fahrenheit, 0.001);

        double kelvin = MathChallenges.convertTemperature(
                32.0,
                MathChallenges.TemperatureUnit.FAHRENHEIT,
                MathChallenges.TemperatureUnit.KELVIN
        );
        assertEquals(273.15, kelvin, 0.001);

        assertEquals(Math.PI * 4.0, MathChallenges.area(new MathChallenges.Circle(2.0)), 0.0001);
        assertEquals(20.0, MathChallenges.area(new MathChallenges.Rectangle(4.0, 5.0)), 0.0001);
        assertEquals(12.0, MathChallenges.area(new MathChallenges.Triangle(6.0, 4.0)), 0.0001);
    }
}
