package com.krev.finances.e2e;

import com.krev.finances.application.event.MovementConfirmatedRequestedEvent;
import com.krev.finances.application.port.out.MovementRepositoryPort;
import com.krev.finances.domain.entity.Movement;
import com.krev.finances.domain.valueobject.MovementType;
import com.krev.finances.infrastructure.configuration.MovementCacheKeyGenerator;
import com.krev.finances.infrastructure.grpc.CreateMovementRequest;
import com.krev.finances.infrastructure.grpc.CreateMovementResponse;
import com.krev.finances.infrastructure.grpc.GetMovementsByMonthRequest;
import com.krev.finances.infrastructure.grpc.GetMovementsByMonthResponse;
import com.krev.finances.infrastructure.grpc.MovementServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.MetadataUtils;
import io.jsonwebtoken.Jwts;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.kafka.support.serializer.JsonDeserializer;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Base64;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = "spring.cache.type=simple")
@EmbeddedKafka(
        partitions = 1,
        topics = "movement.confirmation",
        bootstrapServersProperty = "spring.kafka.bootstrap-servers"
)
class FinancesEndToEndTest {
    private static final String MOVEMENT_CONFIRMATION_TOPIC = "movement.confirmation";
    private static final long USER_ID = 42L;
    private static final KeyPair TEST_KEY_PAIR = generateKeyPair();

    @Autowired
    private EmbeddedKafkaBroker embeddedKafkaBroker;

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private MovementRepositoryPort movementRepository;

    @Autowired
    private MovementCacheKeyGenerator movementCacheKeyGenerator;

    @MockitoBean
    private StringRedisTemplate redisTemplate;

    private final Map<String, Long> cacheVersions = new ConcurrentHashMap<>();

    private ValueOperations<String, String> redisValues;

    private static final int GRPC_PORT = availablePort();

    private ManagedChannel channel;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:h2:mem:finances-e2e;MODE=MySQL;DB_CLOSE_DELAY=-1");
        registry.add("spring.datasource.driver-class-name", () -> "org.h2.Driver");
        registry.add("spring.datasource.username", () -> "sa");
        registry.add("spring.datasource.password", () -> "");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.jpa.properties.hibernate.globally_quoted_identifiers", () -> "true");
        registry.add("jwt.secret.public", () -> Base64.getEncoder().encodeToString(TEST_KEY_PAIR.getPublic().getEncoded()));
        registry.add("server.port", () -> "0");
        registry.add("grpc.server.port", () -> GRPC_PORT);
    }

    @BeforeEach
    void connectToGrpcServer() {
        cacheVersions.clear();
        redisValues = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(redisValues);
        when(redisValues.get(anyString())).thenAnswer(invocation -> {
            Long version = cacheVersions.get(invocation.getArgument(0));
            return version == null ? null : version.toString();
        });
        when(redisValues.increment(anyString())).thenAnswer(invocation ->
                cacheVersions.merge(invocation.getArgument(0), 1L, Long::sum)
        );

        channel = ManagedChannelBuilder.forAddress("localhost", GRPC_PORT)
                .usePlaintext()
                .build();
    }

    @AfterEach
    void closeGrpcChannel() throws InterruptedException {
        if (channel != null) {
            channel.shutdownNow().awaitTermination(5, java.util.concurrent.TimeUnit.SECONDS);
        }
    }

    @Test
    void createsAuthenticatedMovementPersistsItAndPublishesConfirmation() throws Exception {
        Consumer<String, MovementConfirmatedRequestedEvent> consumer = createEventConsumer();
        embeddedKafkaBroker.consumeFromAnEmbeddedTopic(consumer, MOVEMENT_CONFIRMATION_TOPIC);

        MovementServiceGrpc.MovementServiceBlockingStub unauthenticatedStub =
                MovementServiceGrpc.newBlockingStub(channel);
        assertThatThrownBy(() -> unauthenticatedStub.create(createMovementRequest()))
                .isInstanceOf(StatusRuntimeException.class)
                .extracting(exception -> ((StatusRuntimeException) exception).getStatus().getCode())
                .isEqualTo(Status.Code.UNAUTHENTICATED);

        MovementServiceGrpc.MovementServiceBlockingStub authenticatedStub =
                MovementServiceGrpc.newBlockingStub(channel)
                        .withInterceptors(MetadataUtils.newAttachHeadersInterceptor(authorizationHeaders()));

        try (consumer) {
            CreateMovementResponse created = authenticatedStub.create(createMovementRequest());

            assertThat(created.getId()).isPositive();
            assertThat(created.getType()).isEqualTo(com.krev.finances.infrastructure.grpc.MovementType.INCOME);
            assertThat(created.getAmount()).isEqualTo(250L);
            assertThat(created.getUserId()).isEqualTo(USER_ID);

            GetMovementsByMonthResponse movements = authenticatedStub.getMovementsByMonth(
                    GetMovementsByMonthRequest.newBuilder()
                            .setMonth(LocalDate.parse(created.getDate()).getMonthValue())
                            .setYear(LocalDate.parse(created.getDate()).getYear())
                            .build()
            );

            assertThat(movements.getMovementsList()).hasSize(1);
            assertThat(movements.getMovements(0).getId()).isEqualTo(created.getId());
            assertThat(movements.getMovements(0).getUserId()).isEqualTo(USER_ID);
            LocalDate movementDate = LocalDate.parse(created.getDate());
            LocalDate initialDate = movementDate.withDayOfMonth(1);
            LocalDate finalDate = movementDate.withDayOfMonth(movementDate.lengthOfMonth());
            var monthlyCache = cacheManager.getCache("movementByPeriod");
            assertThat(monthlyCache).isNotNull();
            String userCacheKey = (String) movementCacheKeyGenerator.generate(
                    null, null, initialDate, finalDate, USER_ID
            );
            assertThat(monthlyCache.get(userCacheKey)).isNotNull();

            long otherUserId = USER_ID + 1;
            movementRepository.findByDateBetween(initialDate, finalDate, otherUserId);
            String otherUserCacheKey = (String) movementCacheKeyGenerator.generate(
                    null, null, initialDate, finalDate, otherUserId
            );
            assertThat(monthlyCache.get(otherUserCacheKey)).isNotNull();

            movementRepository.save(new Movement(
                    MovementType.EXPENSE,
                    100L,
                    movementDate,
                    "cache invalidation",
                    USER_ID
            ));

            String updatedUserCacheKey = (String) movementCacheKeyGenerator.generate(
                    null, null, initialDate, finalDate, USER_ID
            );
            assertThat(updatedUserCacheKey).isNotEqualTo(userCacheKey);
            assertThat(monthlyCache.get(otherUserCacheKey)).isNotNull();
            GetMovementsByMonthResponse refreshedMovements = authenticatedStub.getMovementsByMonth(
                    GetMovementsByMonthRequest.newBuilder()
                            .setMonth(movementDate.getMonthValue())
                            .setYear(movementDate.getYear())
                            .build()
            );
            assertThat(refreshedMovements.getMovementsList()).hasSize(2);

            ConsumerRecords<String, MovementConfirmatedRequestedEvent> records = consumer.poll(Duration.ofSeconds(10));
            assertThat(records.count()).isEqualTo(1);
            ConsumerRecord<String, MovementConfirmatedRequestedEvent> eventRecord = records.iterator().next();
            assertThat(eventRecord.key()).isEqualTo(Long.toString(created.getId()));
            assertThat(eventRecord.value()).isEqualTo(
                    new MovementConfirmatedRequestedEvent("INCOME", 250L, USER_ID)
            );
        }
    }

    private Consumer<String, MovementConfirmatedRequestedEvent> createEventConsumer() {
        Map<String, Object> properties = KafkaTestUtils.consumerProps(
                "finances-e2e",
                "false",
                embeddedKafkaBroker
        );
        JsonDeserializer<MovementConfirmatedRequestedEvent> valueDeserializer =
                new JsonDeserializer<>(MovementConfirmatedRequestedEvent.class, false);
        valueDeserializer.addTrustedPackages("com.krev.finances.application.event");

        return new org.springframework.kafka.core.DefaultKafkaConsumerFactory<>(
                properties,
                new StringDeserializer(),
                valueDeserializer
        ).createConsumer();
    }

    private CreateMovementRequest createMovementRequest() {
        return CreateMovementRequest.newBuilder()
                .setType(com.krev.finances.infrastructure.grpc.MovementType.INCOME)
                .setAmount(250L)
                .setDescription("e2e income")
                .build();
    }

    private Metadata authorizationHeaders() throws Exception {
        Metadata headers = new Metadata();
        headers.put(
                Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER),
                "Bearer " + createToken()
        );
        return headers;
    }

    private String createToken() throws Exception {
        Instant now = Instant.now();
        String header = encodeBase64Url("{\"alg\":\"RS256\",\"typ\":\"JWT\"}");
        String payload = encodeBase64Url("{\"sub\":\"" + USER_ID + "\",\"iat\":" + now.getEpochSecond()
                + ",\"exp\":" + now.plusSeconds(60).getEpochSecond() + "}");
        String signingInput = header + "." + payload;
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(TEST_KEY_PAIR.getPrivate());
        signature.update(signingInput.getBytes(StandardCharsets.US_ASCII));
        return signingInput + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(signature.sign());
    }

    private String encodeBase64Url(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
    private static int availablePort() {
        try (java.net.ServerSocket socket = new java.net.ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (java.io.IOException exception) {
            throw new IllegalStateException("Could not reserve a gRPC test port", exception);
        }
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
