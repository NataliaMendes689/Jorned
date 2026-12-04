package br.com.dio.bootcamp;

import java.io.Serial;

/**
 * Progresso negado: dev não inscrito, fora do período, conteúdo ainda indisponível ou nada pendente.
 */
public final class ProgressoRecusadoException extends RegraDeNegocioException {

    @Serial
    private static final long serialVersionUID = 1L;

    public ProgressoRecusadoException(String mensagem) {
        super(mensagem);
    }
}
