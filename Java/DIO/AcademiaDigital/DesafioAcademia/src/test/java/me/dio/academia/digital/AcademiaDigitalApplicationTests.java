package me.dio.academia.digital;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AcademiaDigitalApplicationTests {

  @Autowired
  private MockMvc mvc;

  @Test
  void sobeContextoECadastraAlunoFiltradoPorNascimento() throws Exception {
    mvc.perform(post("/alunos").contentType(MediaType.APPLICATION_JSON).content("""
            {"nome":"Bianca Rocha","cpf":"000.000.000-01","bairro":"Centro","dataDeNascimento":"14/03/1998"}
            """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").isNumber());

    mvc.perform(get("/alunos").param("dataDeNascimento", "14/03/1998"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].nome").value("Bianca Rocha"));
  }
}
