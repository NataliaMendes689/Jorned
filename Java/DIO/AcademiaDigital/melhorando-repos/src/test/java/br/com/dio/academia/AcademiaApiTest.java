package br.com.dio.academia;

import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AcademiaApiTest {

    private static final String PROBLEMA = "application/problem+json";

    @Autowired
    private MockMvc mvc;

    private ResultActions enviar(String metodo, String url, String json) throws Exception {
        var pedido = switch (metodo) {
            case "POST" -> post(url);
            default -> put(url);
        };
        return mvc.perform(pedido.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private long criarAluno(String nome, String cpf, String bairro, String nascimento) throws Exception {
        String corpo = enviar("POST", "/alunos", """
                {"nome":"%s","cpf":"%s","bairro":"%s","dataDeNascimento":"%s"}
                """.formatted(nome, cpf, bairro, nascimento))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(corpo, "$.id")).longValue();
    }

    private long criarAvaliacao(long alunoId, double peso) throws Exception {
        String corpo = enviar("POST", "/avaliacoes", """
                {"alunoId":%d,"peso":%s,"altura":1.70}
                """.formatted(alunoId, peso))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(corpo, "$.id")).longValue();
    }

    @Test
    void criaAlunoComCpfSemMascaraELocation() throws Exception {
        enviar("POST", "/alunos", """
                {"nome":"Bianca Rocha","cpf":"123.456.789-09","bairro":"Centro","dataDeNascimento":"1998-03-14"}
                """)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", matchesPattern(".*/alunos/[0-9]+")))
                .andExpect(jsonPath("$.cpf").value("12345678909"))
                .andExpect(jsonPath("$.dataDeNascimento").value("1998-03-14"));
    }

    @Test
    void cpfRepetidoDevolve409() throws Exception {
        criarAluno("Bianca Rocha", "12345678909", "Centro", "1998-03-14");

        enviar("POST", "/alunos", """
                {"nome":"Outra Pessoa","cpf":"123.456.789-09","bairro":"Centro","dataDeNascimento":"1990-01-01"}
                """)
                .andExpect(status().isConflict())
                .andExpect(content().contentType(PROBLEMA))
                .andExpect(jsonPath("$.title").value("Conflict"));
    }

    @Test
    void alunoMenorDeDozeAnosDevolve422() throws Exception {
        String nascimento = LocalDate.now().minusYears(8).toString();
        enviar("POST", "/alunos", """
                {"nome":"Caio Prado","cpf":"98765432100","bairro":"Centro","dataDeNascimento":"%s"}
                """.formatted(nascimento))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("O aluno precisa ter pelo menos 12 anos."));
    }

    @Test
    void corpoInvalidoDevolve400ComErrosPorCampo() throws Exception {
        enviar("POST", "/alunos", """
                {"nome":"","cpf":"111.111.111-12","bairro":"Centro","dataDeNascimento":"2999-01-01"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(PROBLEMA))
                .andExpect(jsonPath("$.erros.nome").exists())
                .andExpect(jsonPath("$.erros.cpf").exists())
                .andExpect(jsonPath("$.erros.dataDeNascimento").exists());
    }

    @Test
    void buscaAlunoOuDevolve404() throws Exception {
        long id = criarAluno("Bianca Rocha", "12345678909", "Centro", "1998-03-14");

        mvc.perform(get("/alunos/{id}", id)).andExpect(jsonPath("$.nome").value("Bianca Rocha"));
        mvc.perform(get("/alunos/{id}", 999_999))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(PROBLEMA));
    }

    @Test
    void filtraPorNascimentoComPaginacao() throws Exception {
        criarAluno("Bianca Rocha", "12345678909", "Centro", "1998-03-14");
        criarAluno("Caio Prado", "98765432100", "Centro", "1985-07-01");
        criarAluno("Diana Luz", "11144477735", "Jardim Azul", "2001-11-30");

        mvc.perform(get("/alunos").param("size", "2"))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].nome").value("Bianca Rocha"))
                .andExpect(jsonPath("$.page.totalElements").value(3))
                .andExpect(jsonPath("$.page.totalPages").value(2));

        mvc.perform(get("/alunos").param("nascidoDe", "1990-01-01").param("nascidoAte", "2000-12-31"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].nome").value("Bianca Rocha"));

        mvc.perform(get("/alunos").param("nascidoDe", "2000-01-01"))
                .andExpect(jsonPath("$.content[0].nome").value("Diana Luz"));

        mvc.perform(get("/alunos").param("nascidoAte", "1990-01-01"))
                .andExpect(jsonPath("$.content[0].nome").value("Caio Prado"));
    }

    @Test
    void filtroComIntervaloInvertidoOuDataMalFormada() throws Exception {
        mvc.perform(get("/alunos").param("nascidoDe", "2000-01-01").param("nascidoAte", "1990-01-01"))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(get("/alunos").param("nascidoDe", "14/03/1998"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(PROBLEMA));
    }

    @Test
    void atualizaAlunoRespeitandoIdadeMinima() throws Exception {
        long id = criarAluno("Bianca Rocha", "12345678909", "Centro", "1998-03-14");

        enviar("PUT", "/alunos/" + id, """
                {"nome":"Bianca Rocha Lima","bairro":"Vila Nova","dataDeNascimento":"1998-03-15"}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bairro").value("Vila Nova"))
                .andExpect(jsonPath("$.cpf").value("12345678909"));

        enviar("PUT", "/alunos/" + id, """
                {"nome":"Bianca Rocha","bairro":"Centro","dataDeNascimento":"%s"}
                """.formatted(LocalDate.now().minusYears(3)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void avaliacoesCalculamImcEListamPorAluno() throws Exception {
        long id = criarAluno("Bianca Rocha", "12345678909", "Centro", "1998-03-14");
        criarAvaliacao(id, 72.0);
        criarAvaliacao(id, 70.0);

        mvc.perform(get("/alunos/{id}/avaliacoes", id))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].imc").value(24.9))
                .andExpect(jsonPath("$[0].alunoNome").value("Bianca Rocha"));

        mvc.perform(get("/avaliacoes").param("size", "1"))
                .andExpect(jsonPath("$.content[0].alunoId").value(id))
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    @Test
    void avaliacaoValidaAlunoEFaixas() throws Exception {
        enviar("POST", "/avaliacoes", """
                {"alunoId":999999,"peso":70,"altura":1.70}
                """).andExpect(status().isNotFound());
        enviar("POST", "/avaliacoes", """
                {"alunoId":1,"peso":5,"altura":3.5}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.peso").exists())
                .andExpect(jsonPath("$.erros.altura").exists());
    }

    @Test
    void excluirAvaliacaoUsaOrphanRemoval() throws Exception {
        long id = criarAluno("Bianca Rocha", "12345678909", "Centro", "1998-03-14");
        long avaliacao = criarAvaliacao(id, 72.0);

        mvc.perform(delete("/avaliacoes/{id}", avaliacao)).andExpect(status().isNoContent());
        mvc.perform(get("/alunos/{id}/avaliacoes", id)).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(delete("/avaliacoes/{id}", 999_999)).andExpect(status().isNotFound());
    }

    @Test
    void matriculaUnicaPorAlunoEFiltroPorBairro() throws Exception {
        long bianca = criarAluno("Bianca Rocha", "12345678909", "Centro", "1998-03-14");
        long caio = criarAluno("Caio Prado", "98765432100", "Jardim Azul", "1985-07-01");

        enviar("POST", "/matriculas", "{\"alunoId\":%d}".formatted(bianca))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bairro").value("Centro"));
        enviar("POST", "/matriculas", "{\"alunoId\":%d}".formatted(caio)).andExpect(status().isCreated());
        enviar("POST", "/matriculas", "{\"alunoId\":%d}".formatted(bianca)).andExpect(status().isConflict());
        enviar("POST", "/matriculas", "{\"alunoId\":999999}").andExpect(status().isNotFound());

        mvc.perform(get("/matriculas")).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/matriculas").param("bairro", "Jardim Azul"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].alunoNome").value("Caio Prado"));
    }

    @Test
    void cancelarMatriculaMantemOAluno() throws Exception {
        long id = criarAluno("Bianca Rocha", "12345678909", "Centro", "1998-03-14");
        String corpo = enviar("POST", "/matriculas", "{\"alunoId\":%d}".formatted(id))
                .andReturn().getResponse().getContentAsString();
        long matricula = ((Number) JsonPath.read(corpo, "$.id")).longValue();

        mvc.perform(delete("/matriculas/{id}", matricula)).andExpect(status().isNoContent());
        mvc.perform(delete("/matriculas/{id}", matricula)).andExpect(status().isNotFound());
        mvc.perform(get("/alunos/{id}", id)).andExpect(status().isOk());
    }

    @Test
    void excluirAlunoLevaMatriculaEAvaliacoes() throws Exception {
        long id = criarAluno("Bianca Rocha", "12345678909", "Centro", "1998-03-14");
        criarAvaliacao(id, 72.0);
        enviar("POST", "/matriculas", "{\"alunoId\":%d}".formatted(id)).andExpect(status().isCreated());

        mvc.perform(delete("/alunos/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(get("/alunos/{id}", id)).andExpect(status().isNotFound());
        mvc.perform(get("/matriculas")).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/avaliacoes")).andExpect(jsonPath("$.content.length()").value(0));
    }
}
