package br.com.dio.padroes.cliente;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import br.com.dio.padroes.cep.CepFake;
import br.com.dio.padroes.cep.CepGateway;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ClienteControllerTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ApplicationContext contexto;
    @Autowired
    EnderecoRepository enderecos;

    private ResultActions enviar(String nome, String cep) throws Exception {
        return mvc.perform(post("/clientes").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"%s\",\"cep\":\"%s\"}".formatted(nome, cep)));
    }

    private long criar(String nome, String cep) throws Exception {
        String corpo = enviar(nome, cep).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(corpo, "$.id")).longValue();
    }

    @Test
    void criaClienteComEnderecoDoCepENormalizaEntrada() throws Exception {
        enviar("  Bianca   Rocha ", "14801-788")
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.nome").value("Bianca Rocha"))
                .andExpect(jsonPath("$.endereco.cep").value("14801788"))
                .andExpect(jsonPath("$.endereco.logradouro").value("Rua dos Ipês"))
                .andExpect(jsonPath("$.endereco.bairro").value("Jardim Primavera"))
                .andExpect(jsonPath("$.endereco.localidade").value("Araraquara"))
                .andExpect(jsonPath("$.endereco.uf").value("SP"));
    }

    @Test
    void reaproveitaEnderecoJaSalvo() throws Exception {
        criar("Bianca Rocha", "01001000");
        criar("Otavio Lima", "01001-000");
        assertThat(enderecos.count()).isEqualTo(1);
        mvc.perform(get("/clientes")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void buscaPorIdEDevolve404QuandoNaoExiste() throws Exception {
        long id = criar("Bianca Rocha", "30140071");
        mvc.perform(get("/clientes/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.endereco.uf").value("MG"));
        mvc.perform(get("/clientes/999999")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail").value("Cliente 999999 não encontrado"));
    }

    @Test
    void atualizaMantendoOProprioNome() throws Exception {
        long id = criar("Bianca Rocha", "01001000");
        mvc.perform(put("/clientes/" + id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Bianca Rocha\",\"cep\":\"14801788\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.endereco.localidade").value("Araraquara"));
        mvc.perform(put("/clientes/999999").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Bianca Rocha\",\"cep\":\"14801788\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void recusaNomeDeOutroCliente() throws Exception {
        criar("Bianca Rocha", "01001000");
        long otavio = criar("Otavio Lima", "01001000");
        enviar("bianca rocha", "01001000").andExpect(status().isConflict());
        mvc.perform(put("/clientes/" + otavio).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Bianca Rocha\",\"cep\":\"01001000\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Já existe cliente com o nome Bianca Rocha"));
    }

    @Test
    void cadeiaRecusaCepMalFormadoENomeIncompleto() throws Exception {
        enviar("Bianca Rocha", "1480").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("CEP deve ter 8 dígitos: 1480"));
        enviar("Bianca", "14801788").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Informe nome e sobrenome"));
    }

    @Test
    void recusaCepInexistente() throws Exception {
        enviar("Bianca Rocha", "99999999").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("CEP 99999999 não encontrado"));
    }

    @Test
    void beanValidationDevolveProblemDetail() throws Exception {
        enviar("", "").andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", "application/problem+json"))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void removeCliente() throws Exception {
        long id = criar("Bianca Rocha", "01001000");
        mvc.perform(delete("/clientes/" + id)).andExpect(status().isNoContent());
        mvc.perform(delete("/clientes/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void beansSaoSingletonsEPerfilPadraoUsaCepFake() {
        assertThat(contexto.getBean(ClienteService.class)).isSameAs(contexto.getBean(ClienteService.class));
        assertThat(contexto.getBeansOfType(CepFake.class)).hasSize(1);
        assertThat(contexto.getBean(CepGateway.class)).isSameAs(contexto.getBean(CepGateway.class));
    }
}
