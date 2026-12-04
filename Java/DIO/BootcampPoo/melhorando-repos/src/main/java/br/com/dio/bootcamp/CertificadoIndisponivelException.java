package br.com.dio.bootcamp;

import java.io.Serial;

/**
 * Certificado pedido antes de o dev concluir todos os conteúdos do bootcamp.
 */
public final class CertificadoIndisponivelException extends RegraDeNegocioException {

    @Serial
    private static final long serialVersionUID = 1L;

    public CertificadoIndisponivelException(String mensagem) {
        super(mensagem);
    }
}
