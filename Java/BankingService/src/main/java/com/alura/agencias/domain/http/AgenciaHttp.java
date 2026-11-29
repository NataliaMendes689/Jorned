package com.alura.agencias.domain.http;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.quarkus.runtime.annotations.RegisterForReflection;

@RegisterForReflection
public class AgenciaHttp {

    @JsonCreator
    public AgenciaHttp(
            @JsonProperty("nome") String nome,
            @JsonProperty("razaoSocial") String razaoSocial,
            @JsonProperty("cnpj") String cnpj,
            @JsonProperty("situacaoCadastral") String situacaoCadastral
    ) {
        this.nome = nome;
        this.razaoSocial = razaoSocial;
        this.cnpj = cnpj;
        this.situacaoCadastral = SituacaoCadastral.valueOf(situacaoCadastral);
    }

    private final String nome;
    private final String razaoSocial;
    private final String cnpj;
    private final SituacaoCadastral situacaoCadastral;

    public String getNome() {
        return nome;
    }

    public String getRazaoSocial() {
        return razaoSocial;
    }

    public String getCnpj() {
        return cnpj;
    }

    public SituacaoCadastral getSituacaoCadastral() {
        return situacaoCadastral;
    }
}
