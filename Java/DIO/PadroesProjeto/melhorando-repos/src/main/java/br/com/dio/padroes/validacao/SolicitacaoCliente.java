package br.com.dio.padroes.validacao;

/** Dados normalizados que percorrem a cadeia de validação; {@code id} é nulo na inclusão. */
public record SolicitacaoCliente(Long id, String nome, String cep) {

    public static SolicitacaoCliente de(Long id, String nome, String cep) {
        return new SolicitacaoCliente(id, nome.trim().replaceAll("\\s+", " "), cep.replace("-", "").trim());
    }
}
