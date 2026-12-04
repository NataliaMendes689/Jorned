package br.com.dio.academia.erro;

/** Dados bem formados que ferem uma regra do domínio; vira 422. */
public class RegraNegocioException extends RuntimeException {
    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
