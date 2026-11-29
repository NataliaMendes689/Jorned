package br.com.alura.domain;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.runtime.annotations.RegisterForReflection;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class NativeSerializationTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void deveSerializarEDesserializarAgenciaSemReflectionOculta() throws Exception {
        Agencia agencia = new Agencia(
                1L,
                "Agencia BSB",
                "Asa Norte AGENCIA BSB",
                "15130254000100",
                "ATIVO"
        );

        String json = objectMapper.writeValueAsString(agencia);
        Agencia restaurada = objectMapper.readValue(json, Agencia.class);

        assertEquals(1L, restaurada.getId());
        assertEquals("Agencia BSB", restaurada.getNome());
        assertEquals("15130254000100", restaurada.getCnpj());
        assertEquals("ATIVO", restaurada.getSituacaoCadastral());
    }

    @Test
    void deveRegistrarEntidadeParaImagemNativa() {
        assertNotNull(Agencia.class.getAnnotation(RegisterForReflection.class));
    }
}
