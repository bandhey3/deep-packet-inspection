package com.tsf.dpi.alertservice.consumer;

import com.tsf.dpi.alertservice.repository.AlertRepository;
import com.tsf.dpi.common.dto.AlertEvent;
import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@Testcontainers
@EmbeddedKafka(
        partitions = 1,
        topics = {"dpi-threat-events"},
        brokerProperties = {"listeners=PLAINTEXT://localhost:${spring.kafka.bootstrap-servers}"})
@TestPropertySource(properties = {
        "spring.kafka.consumer.auto-offset-reset=earliest",
        "kafka.topics.alert=dpi-threat-events",
        // disable mail so no real SMTP calls in tests
        "spring.mail.host=localhost",
        "spring.mail.port=3025",
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.mail.MailSenderAutoConfiguration"
})
class AlertKafkaConsumerIT {

    @Container
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:15");

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",      postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired KafkaTemplate<String, Object> kafkaTemplate;
    @Autowired AlertRepository alertRepository;

    @BeforeEach
    void cleanDb() { alertRepository.deleteAll(); }

    @Test
    void consumer_savesAlert_whenEventPublished() {
        UUID alertId = UUID.randomUUID();

        AlertEvent event = AlertEvent.builder()
                .alertId(alertId)
                .sourceIp("192.168.1.10")
                .destinationIp("10.0.0.1")
                .threatType(ThreatType.SQL_INJECTION)
                .severity(Severity.HIGH)
                .description("SQL injection detected")
                .detectedAt(LocalDateTime.now())
                .build();

        kafkaTemplate.send("dpi-threat-events", "192.168.1.10", event);

        // wait up to 10s for consumer to process and save
        await().atMost(10, TimeUnit.SECONDS).untilAsserted(() -> {
            var found = alertRepository.findByAlertId(alertId);
            assertThat(found).isPresent();
            assertThat(found.get().getSourceIp()).isEqualTo("192.168.1.10");
            assertThat(found.get().getSeverity()).isEqualTo(Severity.HIGH);
        });
    }

    @Test
    void consumer_doesNotDuplicate_whenSameAlertIdPublishedTwice() {
        UUID alertId = UUID.randomUUID();

        AlertEvent event = AlertEvent.builder()
                .alertId(alertId)
                .sourceIp("1.2.3.4")
                .threatType(ThreatType.XSS)
                .severity(Severity.MEDIUM)
                .detectedAt(LocalDateTime.now())
                .build();

        kafkaTemplate.send("dpi-threat-events", "1.2.3.4", event);
        kafkaTemplate.send("dpi-threat-events", "1.2.3.4", event);

        await().atMost(10, TimeUnit.SECONDS).untilAsserted(() ->
                assertThat(alertRepository.findAll())
                        .filteredOn(a -> a.getAlertId().equals(alertId))
                        .hasSize(1)
        );
    }
}