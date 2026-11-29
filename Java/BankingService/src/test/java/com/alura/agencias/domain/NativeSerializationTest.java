package com.alura.agencias.domain;

import com.alura.agencias.domain.http.AgenciaHttp;
import com.alura.agencias.domain.http.SituacaoCadastral;
import com.alura.agencias.domain.messaging.AgenciaMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.runtime.annotations.RegisterForReflection;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class NativeSerializationTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void deveSerializarEDesserializarAgenciaEEnderecoSemReflectionDinamicaOculta() throws Exception {
        Agencia agencia = new Agencia(
                1L,
                "Agencia Centro",
                "Banco Alura S/A",
                "12345678000199",
                new Endereco(1L, "Av Paulista", "Bela Vista", "Conj 10", 1000)
        );

        String json = objectMapper.writeValueAsString(agencia);
        Agencia restaurada = objectMapper.readValue(json, Agencia.class);

        assertEquals(1L, restaurada.getId());
        assertEquals("Agencia Centro", restaurada.getNome());
        assertEquals("12345678000199", restaurada.getCnpj());
        assertEquals("Av Paulista", restaurada.getEndereco().getRua());
        assertEquals(1000, restaurada.getEndereco().getNumero());
    }

    @Test
    void deveDesserializarAgenciaHttpComJsonCreator() throws Exception {
        String jsonAtivo = """
                {
                  "nome": "Agencia Centro",
                  "razaoSocial": "Banco Alura S/A",
                  "cnpj": "12345678000199",
                  "situacaoCadastral": "ATIVO"
                }
                """;
        String jsonInativo = """
                {
                  "nome": "Agencia Centro",
                  "razaoSocial": "Banco Alura S/A",
                  "cnpj": "12345678000199",
                  "situacaoCadastral": "INATIVO"
                }
                """;

        AgenciaHttp ativo = objectMapper.readValue(jsonAtivo, AgenciaHttp.class);
        AgenciaHttp inativo = objectMapper.readValue(jsonInativo, AgenciaHttp.class);

        assertEquals(SituacaoCadastral.ATIVO, ativo.getSituacaoCadastral());
        assertEquals(SituacaoCadastral.INATIVO, inativo.getSituacaoCadastral());
    }

    @Test
    void deveRegistrarDominiosEDtosParaImagemNativa() {
        assertNotNull(Agencia.class.getAnnotation(RegisterForReflection.class));
        assertNotNull(Endereco.class.getAnnotation(RegisterForReflection.class));
        assertNotNull(AgenciaHttp.class.getAnnotation(RegisterForReflection.class));
        assertNotNull(SituacaoCadastral.class.getAnnotation(RegisterForReflection.class));
        assertNotNull(AgenciaMessage.class.getAnnotation(RegisterForReflection.class));
    }
}
