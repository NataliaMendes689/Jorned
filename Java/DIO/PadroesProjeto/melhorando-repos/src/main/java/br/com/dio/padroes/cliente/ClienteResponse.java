package br.com.dio.padroes.cliente;

public record ClienteResponse(Long id, String nome, EnderecoResponse endereco) {

    public record EnderecoResponse(String cep, String logradouro, String bairro, String localidade, String uf) {
    }

    static ClienteResponse de(Cliente c) {
        Endereco e = c.getEndereco();
        return new ClienteResponse(c.getId(), c.getNome(), new EnderecoResponse(
                e.getCep(), e.getLogradouro(), e.getBairro(), e.getLocalidade(), e.getUf()));
    }
}
