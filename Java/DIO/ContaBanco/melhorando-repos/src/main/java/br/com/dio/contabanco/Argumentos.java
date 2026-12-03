package br.com.dio.contabanco;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Modo não interativo pelos {@code main args}, útil em scripts:
 * {@code --numero 1021 --agencia 067-8 --nome "MARIO ANDRADE" --saldo 237.48}.
 * Os quatro campos são obrigatórios e passam pelas mesmas regras do cadastro interativo.
 */
public final class Argumentos {

    private static final List<String> CAMPOS = List.of("--numero", "--agencia", "--nome", "--saldo");

    private Argumentos() {
    }

    public static Conta ler(String[] args) {
        Map<String, String> valores = new HashMap<>();
        for (int i = 0; i < args.length; i += 2) {
            String chave = args[i];
            if (!CAMPOS.contains(chave)) {
                throw new EntradaInvalidaException("Argumento desconhecido: " + chave + ". Use " + String.join(", ", CAMPOS) + ".");
            }
            if (i + 1 >= args.length) {
                throw new EntradaInvalidaException("Falta o valor de " + chave + ".");
            }
            if (valores.put(chave, args[i + 1]) != null) {
                throw new EntradaInvalidaException("Argumento repetido: " + chave + ".");
            }
        }
        for (String campo : CAMPOS) {
            if (!valores.containsKey(campo)) {
                throw new EntradaInvalidaException("Falta o argumento " + campo + ".");
            }
        }
        return new Conta(
                Campos.numero(valores.get("--numero")),
                Campos.agencia(valores.get("--agencia")),
                Campos.nome(valores.get("--nome")),
                Campos.saldo(valores.get("--saldo")));
    }
}
