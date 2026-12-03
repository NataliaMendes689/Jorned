package br.com.dio.banco;

/** Titular identificado pelo CPF; o nome não pode ser vazio. */
public record Cliente(String nome, Cpf cpf) {

    public Cliente {
        if (nome == null || nome.isBlank()) {
            throw new OperacaoInvalidaException("nome do cliente é obrigatório");
        }
        if (cpf == null) {
            throw new OperacaoInvalidaException("CPF do cliente é obrigatório");
        }
        nome = nome.strip();
    }
}
