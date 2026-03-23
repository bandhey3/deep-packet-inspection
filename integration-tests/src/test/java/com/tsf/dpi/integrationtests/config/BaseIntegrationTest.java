package com.tsf.dpi.integrationtests.config;

import com.tsf.dpi.integrationtests.IntegrationTestsApplication;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

/**
 * Base class for all cross-service integration tests.
 *
 * Containers are STATIC — they start once per JVM session and are shared
 * across all test classes that extend this base. This makes the suite fast:
 * Postgres, Kafka and Redis boot once, not once per test class.
 *
 * @DynamicPropertySource overrides spring.datasource.*, spring.kafka.*
 * and spring.data.redis.* at runtime with the actual ports Testcontainers
 * bound on the host machine.
 */
@Testcontainers
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        classes = IntegrationTestsApplication.class   // ← add this
)
public abstract class BaseIntegrationTest {

    // ── Infrastructure containers ─────────────────────────────────────────────

    @Container
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:15")
                    .withDatabaseName("dpi_it_db")
                    .withUsername("dpi_user")
                    .withPassword("dpi_secret");

    @Container
    static final KafkaContainer KAFKA =
            new KafkaContainer(
                    DockerImageName.parse("confluentinc/cp-kafka:7.4.0"));

    @Container
    @SuppressWarnings("resource")
    static final GenericContainer<?> REDIS =
            new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
                    .withExposedPorts(6379);

    // ── Property overrides ────────────────────────────────────────────────────

    @DynamicPropertySource
    static void overrideProperties(DynamicPropertyRegistry registry) {
        // Postgres
        registry.add("spring.datasource.url",      POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);

        // Kafka
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
        registry.add("kafka.topics.threat",  () -> "dpi-threat-events");
        registry.add("kafka.topics.audit",   () -> "audit-events");
        registry.add("kafka.topics.alert",   () -> "dpi-threat-events");

        // Redis
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));

        // Disable mail — no real SMTP in tests
        registry.add("spring.mail.host", () -> "localhost");
        registry.add("spring.mail.port", () -> "3025");

        // Disable Eureka — services discover each other via direct URLs in tests
        registry.add("eureka.client.enabled",               () -> "false");
        registry.add("eureka.client.register-with-eureka",  () -> "false");
        registry.add("eureka.client.fetch-registry",        () -> "false");

        // Use DDL auto=create for tests — fresh schema every run
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
    }

    // ── Test helpers ──────────────────────────────────────────────────────────

    @LocalServerPort
    protected int port;

    @Autowired
    protected TestRestTemplate restTemplate;

    @Autowired(required = false)
    protected KafkaTemplate<String, Object> kafkaTemplate;

    protected String baseUrl(String path) {
        return "http://localhost:" + port + path;
    }
}