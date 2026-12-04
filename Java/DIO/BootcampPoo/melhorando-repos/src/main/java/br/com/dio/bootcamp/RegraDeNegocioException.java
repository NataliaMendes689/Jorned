package br.com.dio.bootcamp;

import java.io.Serial;

/**
 * Base das recusas do domínio: a operação era válida em forma, mas viola uma regra do bootcamp.
 */
public abstract sealed class RegraDeNegocioException extends RuntimeException
        permits InscricaoRecusadaException, ProgressoRecusadoException, CertificadoIndisponivelException {

    @Serial
    private static final long serialVersionUID = 1L;

    protected RegraDeNegocioException(String mensagem) {
        super(mensagem);
    }
}
