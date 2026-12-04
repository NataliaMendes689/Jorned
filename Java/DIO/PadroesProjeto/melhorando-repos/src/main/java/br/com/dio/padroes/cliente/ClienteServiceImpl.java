package br.com.dio.padroes.cliente;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.dio.padroes.cep.CepGateway;
import br.com.dio.padroes.erro.CepNaoEncontradoException;
import br.com.dio.padroes.erro.ClienteNaoEncontradoException;
import br.com.dio.padroes.validacao.RegraCliente;
import br.com.dio.padroes.validacao.SolicitacaoCliente;

@Service
@Transactional
public class ClienteServiceImpl implements ClienteService {

    private final ClienteRepository clientes;
    private final EnderecoRepository enderecos;
    private final CepGateway cepGateway;
    private final RegraCliente validacao;

    public ClienteServiceImpl(ClienteRepository clientes, EnderecoRepository enderecos,
            CepGateway cepGateway, RegraCliente validacao) {
        this.clientes = clientes;
        this.enderecos = enderecos;
        this.cepGateway = cepGateway;
        this.validacao = validacao;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClienteResponse> buscarTodos() {
        return clientes.findAll().stream().map(ClienteResponse::de).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ClienteResponse buscarPorId(Long id) {
        return ClienteResponse.de(encontrar(id));
    }

    @Override
    public ClienteResponse inserir(ClienteRequest request) {
        SolicitacaoCliente s = validar(null, request);
        return ClienteResponse.de(clientes.save(new Cliente(s.nome(), endereco(s.cep()))));
    }

    @Override
    public ClienteResponse atualizar(Long id, ClienteRequest request) {
        Cliente cliente = encontrar(id);
        SolicitacaoCliente s = validar(id, request);
        cliente.atualizar(s.nome(), endereco(s.cep()));
        return ClienteResponse.de(cliente);
    }

    @Override
    public void deletar(Long id) {
        clientes.delete(encontrar(id));
    }

    private SolicitacaoCliente validar(Long id, ClienteRequest request) {
        SolicitacaoCliente s = SolicitacaoCliente.de(id, request.nome(), request.cep());
        validacao.validar(s);
        return s;
    }

    private Cliente encontrar(Long id) {
        return clientes.findById(id).orElseThrow(() -> new ClienteNaoEncontradoException(id));
    }

    private Endereco endereco(String cep) {
        return enderecos.findById(cep).orElseGet(() -> enderecos.save(new Endereco(
                cepGateway.buscar(cep).orElseThrow(() -> new CepNaoEncontradoException(cep)))));
    }
}
