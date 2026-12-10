package com.krev.auth.e2e;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krev.auth.application.event.MovementConfirmatedRequestedEvent;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EmbeddedKafka(
        partitions = 1,
        topics = "movement.confirmation",
        bootstrapServersProperty = "spring.kafka.bootstrap-servers"
)
class AuthEndToEndTest {
    private static final String MOVEMENT_CONFIRMATION_TOPIC = "movement.confirmation";
    private static final KeyPair TEST_KEY_PAIR = generateKeyPair();
    private static final String EMAIL = "e2e@example.com";
    private static final String PASSWORD = "secure-password-123";

    @Autowired
    private EmbeddedKafkaBroker embeddedKafkaBroker;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private JwtDecoder jwtDecoder;

    @Value("${local.server.port}")
    private int port;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:h2:mem:auth-e2e;MODE=MySQL;DB_CLOSE_DELAY=-1");
        registry.add("spring.datasource.driver-class-name", () -> "org.h2.Driver");
        registry.add("spring.datasource.username", () -> "sa");
        registry.add("spring.datasource.password", () -> "");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.jpa.properties.hibernate.globally_quoted_identifiers", () -> "true");
        registry.add("jwt.secret.private", () -> Base64.getEncoder().encodeToString(TEST_KEY_PAIR.getPrivate().getEncoded()));
        registry.add("jwt.secret.public", () -> Base64.getEncoder().encodeToString(TEST_KEY_PAIR.getPublic().getEncoded()));
    }

    @Test
    void registersLogsInProtectsUserInformationAndProcessesMovementEventsIdempotently() throws Exception {
        HttpResponse<String> registration = post(
                "/auth/register", Map.of("username", "e2e-user", "email", EMAIL, "password", PASSWORD)
        );

        assertThat(registration.statusCode()).isEqualTo(200);
        assertThat(objectMapper.readTree(registration.body()).path("token").asText()).isNotBlank();
        assertThat(objectMapper.readTree(registration.body()).path("refreshToken").asText()).isNotBlank();

        HttpResponse<String> login = post(
                "/auth/login", Map.of("username", "e2e-user", "email", EMAIL, "password", PASSWORD)
        );

        assertThat(login.statusCode()).isEqualTo(200);
        String loginToken = objectMapper.readTree(login.body()).path("token").asText();
        assertThat(loginToken).isNotBlank();
        String refreshToken = objectMapper.readTree(login.body()).path("refreshToken").asText();
        assertThat(refreshToken).isNotBlank();

        HttpResponse<String> refresh = post("/auth/refresh", Map.of("refreshToken", refreshToken));
        assertThat(refresh.statusCode()).isEqualTo(200);
        JsonNode refreshedTokens = objectMapper.readTree(refresh.body());
        assertThat(refreshedTokens.path("token").asText()).isNotBlank();
        assertThat(refreshedTokens.path("refreshToken").asText()).isEqualTo(refreshToken);
        String refreshedAccessToken = refreshedTokens.path("token").asText();

        HttpResponse<String> unauthorized = getProfile(null);
        assertThat(unauthorized.statusCode()).isEqualTo(401);

        HttpResponse<String> initialProfile = getProfile(refreshedAccessToken);
        assertThat(initialProfile.statusCode()).isEqualTo(200);
        JsonNode profile = objectMapper.readTree(initialProfile.body());
        assertThat(profile.path("email").asText()).isEqualTo(EMAIL);
        assertThat(profile.path("balance").asLong()).isZero();

        long userId = Long.parseLong(jwtDecoder.decode(refreshedAccessToken).getSubject());

        Properties producerProperties = new Properties();
        producerProperties.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, embeddedKafkaBroker.getBrokersAsString());

        try (KafkaProducer<String, String> producer = new KafkaProducer<>(
                producerProperties,
                new StringSerializer(),
                new StringSerializer())) {
            producer.send(new ProducerRecord<>(MOVEMENT_CONFIRMATION_TOPIC, "1",
                    objectMapper.writeValueAsString(new MovementConfirmatedRequestedEvent("INCOME", 100L, userId))))
                    .get(10, TimeUnit.SECONDS);
            producer.send(new ProducerRecord<>(MOVEMENT_CONFIRMATION_TOPIC, "1",
                    objectMapper.writeValueAsString(new MovementConfirmatedRequestedEvent("INCOME", 100L, userId))))
                    .get(10, TimeUnit.SECONDS);
            producer.send(new ProducerRecord<>(MOVEMENT_CONFIRMATION_TOPIC, "2",
                    objectMapper.writeValueAsString(new MovementConfirmatedRequestedEvent("EXPENSE", 25L, userId))))
                    .get(10, TimeUnit.SECONDS);
        }

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
            HttpResponse<String> profileResponse = getProfile(refreshedAccessToken);
            assertThat(profileResponse.statusCode()).isEqualTo(200);
            assertThat(objectMapper.readTree(profileResponse.body()).path("balance").asLong()).isEqualTo(75L);
        });
    }

    private HttpResponse<String> post(String path, Map<String, String> requestBody) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(requestBody)))
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> getProfile(String token) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/user/me"));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return httpClient.send(request.GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private static KeyPair generateKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (Exception exception) {
            throw new IllegalStateException("Could not generate test JWT keys", exception);
        }
    }
}
