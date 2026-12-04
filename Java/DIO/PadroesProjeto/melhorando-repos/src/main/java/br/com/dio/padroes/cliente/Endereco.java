package br.com.dio.padroes.cliente;

import br.com.dio.padroes.cep.DadosCep;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** Endereço identificado pelo CEP e compartilhado entre clientes. */
@Entity
public class Endereco {

    @Id
    private String cep;
    private String logradouro;
    private String bairro;
    private String localidade;
    private String uf;

    protected Endereco() {
    }

    public Endereco(DadosCep dados) {
        this.cep = dados.cep();
        this.logradouro = dados.logradouro();
        this.bairro = dados.bairro();
        this.localidade = dados.localidade();
        this.uf = dados.uf();
    }

    public String getCep() { return cep; }
    public String getLogradouro() { return logradouro; }
    public String getBairro() { return bairro; }
    public String getLocalidade() { return localidade; }
    public String getUf() { return uf; }
}
