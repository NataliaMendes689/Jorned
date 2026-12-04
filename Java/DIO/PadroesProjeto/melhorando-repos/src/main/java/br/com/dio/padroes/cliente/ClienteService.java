package br.com.dio.padroes.cliente;

import java.util.List;

/** Facade: um ponto único para o controller, escondendo validação, consulta de CEP e persistência. */
public interface ClienteService {

    List<ClienteResponse> buscarTodos();

    ClienteResponse buscarPorId(Long id);

    ClienteResponse inserir(ClienteRequest request);

    ClienteResponse atualizar(Long id, ClienteRequest request);

    void deletar(Long id);
}
