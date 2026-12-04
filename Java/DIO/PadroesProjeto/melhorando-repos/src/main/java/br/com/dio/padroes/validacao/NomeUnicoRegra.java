package br.com.dio.padroes.validacao;

import org.springframework.http.HttpStatus;

import br.com.dio.padroes.cliente.ClienteRepository;
import br.com.dio.padroes.erro.RegraVioladaException;

public class NomeUnicoRegra extends RegraCliente {

    private static final long SEM_ID = -1L;
    private final ClienteRepository clientes;

    public NomeUnicoRegra(ClienteRepository clientes) {
        this.clientes = clientes;
    }

    @Override
    protected void verificar(SolicitacaoCliente s) {
        Long id = s.id() == null ? SEM_ID : s.id();
        if (clientes.existsByNomeIgnoreCaseAndIdNot(s.nome(), id)) {
            throw new RegraVioladaException(HttpStatus.CONFLICT, "Já existe cliente com o nome " + s.nome());
        }
    }
}
