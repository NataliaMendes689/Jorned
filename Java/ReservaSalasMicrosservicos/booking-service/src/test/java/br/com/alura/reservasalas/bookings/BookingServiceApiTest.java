package br.com.alura.reservasalas.bookings;

import br.com.alura.reservasalas.bookings.domain.StatusReserva;
import br.com.alura.reservasalas.bookings.event.ReservaCriadaEvent;
import br.com.alura.reservasalas.bookings.event.ReservaRegistradaEvent;
import br.com.alura.reservasalas.bookings.messaging.AnaliseReservaConsumer;
import br.com.alura.reservasalas.bookings.messaging.MessagingConfig;
import br.com.alura.reservasalas.bookings.messaging.NotificacaoReservaConsumer;
import br.com.alura.reservasalas.bookings.repository.ReservaRepository;
import com.github.tomakehurst.wiremock.WireMockServer;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.UUID;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "app.messaging.enabled=false",
        "spring.rabbitmq.listener.simple.auto-startup=false",
        "spring.kafka.listener.auto-startup=false"
})
@AutoConfigureMockMvc
class BookingServiceApiTest {

    static final WireMockServer ROOM_WIREMOCK = new WireMockServer(wireMockConfig().dynamicPort());

    @BeforeAll
    static void startWireMock() {
        ROOM_WIREMOCK.start();
    }

    @AfterAll
    static void stopWireMock() {
        ROOM_WIREMOCK.stop();
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("app.room-service.url", () -> "http://localhost:" + ROOM_WIREMOCK.port());
    }

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ReservaRepository reservaRepository;

    @Value("${app.jwt.secret}")
    String jwtSecret;

    @MockitoBean
    RabbitTemplate rabbitTemplate;

    @MockitoBean
    KafkaTemplate<String, Object> kafkaTemplate;

    @BeforeEach
    void setupWireMock() {
        ROOM_WIREMOCK.resetAll();
    }

    @AfterEach
    void cleanDb() {
        reservaRepository.deleteAll();
    }

    @Test
    void deveValidarSegurancaConflitosComunicacaoWireMockPublicacaoEventosEIdempotencia() throws Exception {
        String user1Token = gerarJwt("ana@alura.com", 10L, "USER");
        String user2Token = gerarJwt("bruno@alura.com", 20L, "USER");
        String adminToken = gerarJwt("admin@alura.com", 1L, "ADMIN");

        ROOM_WIREMOCK.stubFor(get("/api/v1/salas/1")
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"id\":1,\"nome\":\"Sala Alpha\",\"capacidade\":12,\"andar\":2,\"ativa\":true}")));

        ROOM_WIREMOCK.stubFor(get("/api/v1/salas/2")
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"id\":2,\"nome\":\"Sala Inativa\",\"capacidade\":8,\"andar\":1,\"ativa\":false}")));

        ROOM_WIREMOCK.stubFor(get("/api/v1/salas/99")
                .willReturn(aResponse().withStatus(404)));

        // 401 sem token
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/reservas"))
                .andExpect(status().isUnauthorized());

        // Criar reserva valida -> 201 + publica RabbitMQ & Kafka
        LocalDateTime inicio = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime fim = inicio.plusHours(2);
        String body = "{\"salaId\":1,\"inicio\":\"" + inicio + "\",\"fim\":\"" + fim + "\"}";

        mockMvc.perform(post("/api/v1/reservas")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("CONFIRMADA")));

        verify(rabbitTemplate).convertAndSend(
                eq(MessagingConfig.RABBIT_EXCHANGE),
                eq(MessagingConfig.RABBIT_ROUTING_KEY),
                any(ReservaCriadaEvent.class)
        );
        verify(kafkaTemplate).send(
                eq(MessagingConfig.KAFKA_TOPIC),
                eq("1"),
                any(ReservaRegistradaEvent.class)
        );

        // Conflito de horario na mesma sala -> 409
        mockMvc.perform(post("/api/v1/reservas")
                        .header("Authorization", "Bearer " + user2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());

        // Sala inativa -> 409; sala inexistente -> 404
        mockMvc.perform(post("/api/v1/reservas")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"salaId\":2,\"inicio\":\"" + inicio + "\",\"fim\":\"" + fim + "\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/v1/reservas")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"salaId\":99,\"inicio\":\"" + inicio + "\",\"fim\":\"" + fim + "\"}"))
                .andExpect(status().isNotFound());

        Long reservaId = reservaRepository.findAll().getFirst().getId();

        // Outro usuario tentando cancelar -> 403; ADMIN ou dono -> 204
        mockMvc.perform(delete("/api/v1/reservas/" + reservaId)
                        .header("Authorization", "Bearer " + user2Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/reservas/" + reservaId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        // Idempotencia dos consumidores (mesmo eventId ignorado)
        NotificacaoReservaConsumer notifConsumer = new NotificacaoReservaConsumer();
        ReservaCriadaEvent criadaEvent = new ReservaCriadaEvent("evt-1", "v1", 1L, 1L, 10L, "ana@alura.com", inicio, fim, Instant.now());
        assertThat(notifConsumer.consumir(criadaEvent)).isTrue();
        assertThat(notifConsumer.consumir(criadaEvent)).isFalse();
        assertThat(notifConsumer.totalProcessadas()).isEqualTo(1);

        AnaliseReservaConsumer analiseConsumer = new AnaliseReservaConsumer();
        ReservaRegistradaEvent regEvent = new ReservaRegistradaEvent("evt-2", "v1", 1L, 1L, 10L, 120L, StatusReserva.CONFIRMADA, Instant.now());
        assertThat(analiseConsumer.consumir(regEvent)).isTrue();
        assertThat(analiseConsumer.consumir(regEvent)).isFalse();
        assertThat(analiseConsumer.totalEventos()).isEqualTo(1);
        assertThat(analiseConsumer.totalMinutos()).isEqualTo(120L);

        // OpenAPI /api-docs disponivel
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/v1/reservas")));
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
