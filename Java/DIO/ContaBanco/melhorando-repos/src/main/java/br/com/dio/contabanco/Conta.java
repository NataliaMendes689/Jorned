package br.com.dio.contabanco;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Conta recém-criada. Invariantes garantidas na construção: número positivo,
 * agência no formato {@code 067-8}, nome sem espaços sobrando e saldo em
 * {@link BigDecimal} com exatamente duas casas, nunca negativo.
 */
public record Conta(int numero, String agencia, String nomeCliente, BigDecimal saldo) {

    public Conta {
        Objects.requireNonNull(agencia, "agencia");
        Objects.requireNonNull(nomeCliente, "nomeCliente");
        Objects.requireNonNull(saldo, "saldo");
        if (numero <= 0) {
            throw new EntradaInvalidaException("O número da conta deve ser positivo.");
        }
        if (!agencia.matches(Campos.FORMATO_AGENCIA)) {
            throw new EntradaInvalidaException("A agência deve ter o formato 067-8.");
        }
        nomeCliente = nomeCliente.strip().replaceAll("\\s+", " ");
        if (nomeCliente.isEmpty()) {
            throw new EntradaInvalidaException("O nome do cliente não pode ficar vazio.");
        }
        if (saldo.signum() < 0) {
            throw new EntradaInvalidaException("O saldo inicial não pode ser negativo.");
        }
        if (saldo.stripTrailingZeros().scale() > 2) {
            throw new EntradaInvalidaException("O saldo aceita no máximo duas casas decimais.");
        }
        saldo = saldo.setScale(2, RoundingMode.UNNECESSARY);
    }
}
