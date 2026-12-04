package br.com.dio.padroes.cep;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Testa o Adapter do ViaCEP sem rede: o servidor HTTP é simulado. */
class ViaCepProvedorTest {

    private MockRestServiceServer servidor;
    private ViaCepProvedor provedor;

    @BeforeEach
    void preparar() {
        RestClient.Builder builder = RestClient.builder();
        servidor = MockRestServiceServer.bindTo(builder).build();
        provedor = new ViaCepProvedor(builder, "http://viacep.teste/ws");
    }

    @Test
    void adaptaRespostaParaDadosCep() {
        servidor.expect(requestTo("http://viacep.teste/ws/01001000/json/")).andRespond(withSuccess("""
                {"cep":"01001-000","logradouro":"Praça das Acácias","bairro":"Centro",
                 "localidade":"São Paulo","uf":"SP"}""", MediaType.APPLICATION_JSON));
        assertThat(provedor.buscar("01001000"))
                .contains(new DadosCep("01001000", "Praça das Acácias", "Centro", "São Paulo", "SP"));
    }

    @Test
    void cepInexistenteViraVazio() {
        servidor.expect(requestTo("http://viacep.teste/ws/99999999/json/"))
                .andRespond(withSuccess("{\"erro\":true}", MediaType.APPLICATION_JSON));
        assertThat(provedor.buscar("99999999")).isEmpty();
    }
}
