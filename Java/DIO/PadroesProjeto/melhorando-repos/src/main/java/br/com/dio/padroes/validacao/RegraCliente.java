package br.com.dio.padroes.validacao;

/** Chain of Responsibility: cada regra valida a sua parte e repassa para a próxima. */
public abstract class RegraCliente {

    private RegraCliente proxima;

    public RegraCliente encadear(RegraCliente proxima) {
        this.proxima = proxima;
        return proxima;
    }

    public final void validar(SolicitacaoCliente solicitacao) {
        verificar(solicitacao);
        if (proxima != null) {
            proxima.validar(solicitacao);
        }
    }

    /** @throws br.com.dio.padroes.erro.RegraVioladaException quando a regra não é atendida */
    protected abstract void verificar(SolicitacaoCliente solicitacao);
}
