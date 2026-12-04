package br.com.dio.bootcamp;

import java.io.Serial;

/**
 * Inscrição negada: prazo encerrado ou dev já inscrito no bootcamp.
 */
public final class InscricaoRecusadaException extends RegraDeNegocioException {

    @Serial
    private static final long serialVersionUID = 1L;

    public InscricaoRecusadaException(String mensagem) {
        super(mensagem);
    }
}
