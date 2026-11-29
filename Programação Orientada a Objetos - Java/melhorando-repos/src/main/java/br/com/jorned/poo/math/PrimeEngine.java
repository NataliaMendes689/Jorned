package br.com.jorned.poo.math;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class PrimeEngine {

    private PrimeEngine() {
    }

    public static boolean isPrime(int n) {
        if (n <= 1) {
            return false;
        }
        if (n <= 3) {
            return true;
        }
        if (n % 2 == 0 || n % 3 == 0) {
            return false;
        }
        for (int i = 5; (long) i * i <= n; i += 6) {
            if (n % i == 0 || n % (i + 2) == 0) {
                return false;
            }
        }
        return true;
    }

    /**
     * Lista todos os primos ate {@code limit} usando o Crivo de Eratostenes em O(n log log n).
     */
    public static List<Integer> sieveUpTo(int limit) {
        if (limit < 2) {
            return List.of();
        }
        boolean[] isPrime = new boolean[limit + 1];
        Arrays.fill(isPrime, true);
        isPrime[0] = false;
        isPrime[1] = false;

        for (int p = 2; (long) p * p <= limit; p++) {
            if (isPrime[p]) {
                for (int multiple = p * p; multiple <= limit; multiple += p) {
                    isPrime[multiple] = false;
                }
            }
        }

        List<Integer> primes = new ArrayList<>();
        for (int i = 2; i <= limit; i++) {
            if (isPrime[i]) {
                primes.add(i);
            }
        }
        return List.copyOf(primes);
    }

    public static int nextPrimeAfter(int n) {
        int candidate = Math.max(2, n + 1);
        while (!isPrime(candidate)) {
            candidate++;
        }
        return candidate;
    }
}
