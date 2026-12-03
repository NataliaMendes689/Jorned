package br.com.dio.iphone.telefone;

import br.com.dio.iphone.OperacaoInvalidaException;

/** Número só com dígitos, de 8 a 13, aceitando espaços, hífens, parênteses e "+" na entrada. */
public record NumeroTelefone(String digitos) {

    public NumeroTelefone {
        if (digitos == null || !digitos.matches("\\d{8,13}")) {
            throw new OperacaoInvalidaException("Número de telefone inválido: " + digitos);
        }
    }

    public static NumeroTelefone de(String texto) {
        String limpo = texto.replaceAll("[\\s()+-]", "");
        if (!limpo.matches("\\d*")) {
            throw new OperacaoInvalidaException("Número de telefone inválido: " + texto);
        }
        return new NumeroTelefone(limpo);
    }
}
