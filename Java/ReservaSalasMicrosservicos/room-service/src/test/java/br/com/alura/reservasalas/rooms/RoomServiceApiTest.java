package br.com.alura.reservasalas.rooms;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RoomServiceApiTest {

    @Autowired
    MockMvc mockMvc;

    @Value("${app.jwt.secret}")
    String jwtSecret;

    @Test
    void deveAplicarRegrasDeAcessoCrudDeSalasEOpenApi() throws Exception {
        String userToken = gerarJwt("ana@alura.com", 1L, "USER");
        String adminToken = gerarJwt("admin@alura.com", 2L, "ADMIN");

        // Sem token retorna 401
        mockMvc.perform(get("/api/v1/salas"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)));

        // USER tentando criar sala recebe 403
        mockMvc.perform(post("/api/v1/salas")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Sala Orion\",\"capacidade\":10,\"andar\":3}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status", is(403)));

        // ADMIN cria sala e USER consegue consultar
        mockMvc.perform(post("/api/v1/salas")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Sala Orion\",\"capacidade\":10,\"andar\":3}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome", is("Sala Orion")))
                .andExpect(jsonPath("$.ativa", is(true)));

        mockMvc.perform(get("/api/v1/salas/1")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capacidade", is(10)));

        // ADMIN desativa sala
        mockMvc.perform(delete("/api/v1/salas/1")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/salas/1")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativa", is(false)));

        mockMvc.perform(get("/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/v1/salas")));
    }

    private String gerarJwt(String email, Long uid, String role) {
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(email)
                .claim("uid", uid)
                .claim("role", role)
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plusSeconds(3600)))
                .signWith(Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }
}
