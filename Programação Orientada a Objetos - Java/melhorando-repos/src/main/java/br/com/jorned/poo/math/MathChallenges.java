package br.com.jorned.poo.math;

import java.math.BigInteger;
import java.util.Objects;

public final class MathChallenges {

    private MathChallenges() {
    }

    public enum TemperatureUnit {
        CELSIUS,
        FAHRENHEIT,
        KELVIN
    }

    public sealed interface Shape permits Circle, Rectangle, Triangle {
    }

    public record Circle(double radius) implements Shape {
        public Circle {
            if (radius <= 0) {
                throw new IllegalArgumentException("Raio deve ser positivo");
            }
        }
    }

    public record Rectangle(double width, double height) implements Shape {
        public Rectangle {
            if (width <= 0 || height <= 0) {
                throw new IllegalArgumentException("Largura e altura devem ser positivas");
            }
        }
    }

    public record Triangle(double base, double height) implements Shape {
        public Triangle {
            if (base <= 0 || height <= 0) {
                throw new IllegalArgumentException("Base e altura devem ser positivas");
            }
        }
    }

    public static BigInteger factorial(int n) {
        if (n < 0) {
            throw new IllegalArgumentException("Fatorial nao definido para numeros negativos");
        }
        BigInteger acc = BigInteger.ONE;
        for (int i = 2; i <= n; i++) {
            acc = acc.multiply(BigInteger.valueOf(i));
        }
        return acc;
    }

    public static double convertTemperature(double value, TemperatureUnit from, TemperatureUnit to) {
        Objects.requireNonNull(from, "Unidade de origem obrigatoria");
        Objects.requireNonNull(to, "Unidade de destino obrigatoria");

        double celsius = switch (from) {
            case CELSIUS -> value;
            case FAHRENHEIT -> (value - 32.0) * 5.0 / 9.0;
            case KELVIN -> value - 273.15;
        };

        return switch (to) {
            case CELSIUS -> celsius;
            case FAHRENHEIT -> (celsius * 9.0 / 5.0) + 32.0;
            case KELVIN -> celsius + 273.15;
        };
    }

    public static double area(Shape shape) {
        Objects.requireNonNull(shape, "Forma obrigatoria");
        return switch (shape) {
            case Circle(double r) -> Math.PI * r * r;
            case Rectangle(double w, double h) -> w * h;
            case Triangle(double b, double h) -> (b * h) / 2.0;
        };
    }
}
