package br.com.dio.academia.erro;

/** Estado atual impede a operação (CPF repetido, aluno já matriculado); vira 409. */
public class ConflitoException extends RuntimeException {
    public ConflitoException(String mensagem) {
        super(mensagem);
    }
}
