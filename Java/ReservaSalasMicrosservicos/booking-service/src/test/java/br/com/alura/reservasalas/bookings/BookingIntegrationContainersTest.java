package br.com.alura.reservasalas.bookings;

import br.com.alura.reservasalas.bookings.dto.ReservaRequest;
import br.com.alura.reservasalas.bookings.dto.ReservaResponse;
import br.com.alura.reservasalas.bookings.messaging.AnaliseReservaConsumer;
import br.com.alura.reservasalas.bookings.messaging.NotificacaoReservaConsumer;
import br.com.alura.reservasalas.bookings.repository.ReservaRepository;
import com.github.tomakehurst.wiremock.WireMockServer;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.UUID;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

@SpringBootTest(webEnvironment = RANDOM_PORT)
@Testcontainers(disabledWithoutDocker = true)
class BookingIntegrationContainersTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    static final RabbitMQContainer RABBITMQ = new RabbitMQContainer(
            DockerImageName.parse("rabbitmq:3.13-management-alpine")
    );

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer(
            DockerImageName.parse("apache/kafka-native:3.8.0")
    );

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
    static void overrideProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);

        registry.add("spring.rabbitmq.host", RABBITMQ::getHost);
        registry.add("spring.rabbitmq.port", RABBITMQ::getAmqpPort);
        registry.add("spring.rabbitmq.username", RABBITMQ::getAdminUsername);
        registry.add("spring.rabbitmq.password", RABBITMQ::getAdminPassword);

        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
        registry.add("app.room-service.url", () -> "http://localhost:" + ROOM_WIREMOCK.port());
    }

    @Autowired
    TestRestTemplate restTemplate;

    @Autowired
    ReservaRepository reservaRepository;

    @Autowired
    NotificacaoReservaConsumer notificacaoConsumer;

    @Autowired
    AnaliseReservaConsumer analiseConsumer;

    @Value("${app.jwt.secret}")
    String jwtSecret;

    @BeforeEach
    void setup() {
        ROOM_WIREMOCK.resetAll();
        ROOM_WIREMOCK.stubFor(get("/api/v1/salas/1")
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"id\":1,\"nome\":\"Sala Aurora\",\"capacidade\":20,\"andar\":5,\"ativa\":true}")));
    }

    @AfterEach
    void cleanup() {
        reservaRepository.deleteAll();
        notificacaoConsumer.limpar();
        analiseConsumer.limpar();
    }

    @Test
    void devePersistirNoPostgresValidarConflitoEPublicarEConsumirEventosNoRabbitMqEKafka() {
        String token = gerarJwt("ana@alura.com", 42L, "USER");
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);

        LocalDateTime inicio = LocalDateTime.now().plusDays(2).withHour(14).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime fim = inicio.plusMinutes(90);
        ReservaRequest request = new ReservaRequest(1L, inicio, fim);

        ResponseEntity<ReservaResponse> criada = restTemplate.postForEntity(
                "/api/v1/reservas",
                new HttpEntity<>(request, headers),
                ReservaResponse.class
        );

        assertThat(criada.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(criada.getBody()).isNotNull();
        assertThat(reservaRepository.count()).isEqualTo(1L);

        // Conflito no PostgreSQL retorna 409
        ResponseEntity<String> conflito = restTemplate.postForEntity(
                "/api/v1/reservas",
                new HttpEntity<>(request, headers),
                String.class
        );
        assertThat(conflito.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // Verifica entrega e consumo efetivo no RabbitMQ e no Kafka
        Awaitility.await()
                .atMost(Duration.ofSeconds(30))
                .untilAsserted(() -> {
                    assertThat(notificacaoConsumer.totalProcessadas()).isEqualTo(1);
                    assertThat(analiseConsumer.totalEventos()).isEqualTo(1);
                    assertThat(analiseConsumer.totalMinutos()).isEqualTo(90L);
                });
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
