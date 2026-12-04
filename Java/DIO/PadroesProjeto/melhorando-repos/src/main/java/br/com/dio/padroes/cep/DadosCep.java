package br.com.dio.padroes.cep;

/** Endereço devolvido por um provedor de CEP, já no formato do domínio. */
public record DadosCep(String cep, String logradouro, String bairro, String localidade, String uf) {
}
