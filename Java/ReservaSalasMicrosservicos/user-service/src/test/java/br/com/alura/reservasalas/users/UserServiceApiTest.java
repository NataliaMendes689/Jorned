package br.com.alura.reservasalas.users;

import br.com.alura.reservasalas.users.service.TotpService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UserServiceApiTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    TotpService totpService;

    @Test
    void deveExecutarCicloCompletoDeRegistroPerfis2faTotpLogoutEOpenApi() throws Exception {
        // Sem autenticacao retorna 401 padronizado
        mockMvc.perform(get("/api/v1/usuarios/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)));

        // Registrar USER e ADMIN
        mockMvc.perform(post("/api/v1/auth/registrar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Ana\",\"email\":\"ana@alura.com\",\"senha\":\"123456\",\"role\":\"USER\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role", is("USER")));

        mockMvc.perform(post("/api/v1/auth/registrar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Admin\",\"email\":\"admin@alura.com\",\"senha\":\"123456\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role", is("ADMIN")));

        // Login USER e verificar acesso /me permitido e /usuarios bloqueado (403)
        String userToken = extrairToken(mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana@alura.com\",\"senha\":\"123456\"}"))
                .andExpect(status().isOk())
                .andReturn());

        mockMvc.perform(get("/api/v1/usuarios/me")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email", is("ana@alura.com")));

        mockMvc.perform(get("/api/v1/usuarios")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status", is(403)));

        // Admin lista todos os usuarios
        String adminToken = extrairToken(mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@alura.com\",\"senha\":\"123456\"}"))
                .andExpect(status().isOk())
                .andReturn());

        mockMvc.perform(get("/api/v1/usuarios")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // Ciclo 2FA TOTP: ativar -> confirmar -> exigir TOTP no login -> desativar
        MvcResult ativarRes = mockMvc.perform(post("/api/v1/auth/2fa/ativar")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.otpauthUri", containsString("otpauth://totp/")))
                .andReturn();
        String segredo = objectMapper.readTree(ativarRes.getResponse().getContentAsString())
                .get("segredoSetup").asText();

        String codigoValido = totpService.gerarCodigoAtual(segredo);
        mockMvc.perform(post("/api/v1/auth/2fa/confirmar")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"" + codigoValido + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totpAtivo", is(true)));

        // Login sem TOTP deve falhar com 401 + requer2fa=true
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana@alura.com\",\"senha\":\"123456\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.requer2fa", is(true)));

        // Login com TOTP valido deve retornar novo token
        String userToken2fa = extrairToken(mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ana@alura.com\",\"senha\":\"123456\",\"codigoTotp\":\"" + codigoValido + "\"}"))
                .andExpect(status().isOk())
                .andReturn());

        // Desativar 2FA e validar logout revogando token
        mockMvc.perform(post("/api/v1/auth/2fa/desativar")
                        .header("Authorization", "Bearer " + userToken2fa)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"" + codigoValido + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totpAtivo", is(false)));

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + userToken2fa))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/usuarios/me")
                        .header("Authorization", "Bearer " + userToken2fa))
                .andExpect(status().isUnauthorized());

        // Contrato OpenAPI disponivel em /api-docs
        mockMvc.perform(get("/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/v1/auth/login")));
    }

    private String extrairToken(MvcResult result) throws Exception {
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }
}
