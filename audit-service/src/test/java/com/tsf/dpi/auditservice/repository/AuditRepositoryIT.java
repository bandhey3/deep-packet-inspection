package com.tsf.dpi.auditservice.repository;

import com.tsf.dpi.auditservice.entity.AuditLog;
import com.tsf.dpi.common.enums.ActionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers
class AuditRepositoryIT {

    @Container
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:15");

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",      postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired AuditRepository auditRepository;

    @BeforeEach
    void setUp() { auditRepository.deleteAll(); }

    @Test
    void existsByEventId_returnsTrue_whenEventExists() {
        UUID eventId = UUID.randomUUID();
        auditRepository.save(log(eventId, "PACKET", "1.2.3.4:80", ActionType.BLOCK, "dpi-engine"));
        assertThat(auditRepository.existsByEventId(eventId)).isTrue();
    }

    @Test
    void existsByEventId_returnsFalse_whenEventMissing() {
        assertThat(auditRepository.existsByEventId(UUID.randomUUID())).isFalse();
    }

    @Test
    void findByEntityType_returnsMatchingLogs() {
        auditRepository.save(log(UUID.randomUUID(), "PACKET", "1.2.3.4:80", ActionType.BLOCK, "dpi-engine"));
        auditRepository.save(log(UUID.randomUUID(), "PACKET", "2.2.2.2:80", ActionType.ALLOW, "dpi-engine"));
        auditRepository.save(log(UUID.randomUUID(), "IP",     "3.3.3.3",    ActionType.BLOCK, "firewall-service"));

        List<AuditLog> packets = auditRepository.findByEntityTypeOrderByTimestampDesc("PACKET");
        assertThat(packets).hasSize(2);
        assertThat(packets).allMatch(a -> a.getEntityType().equals("PACKET"));
    }

    @Test
    void findByActionType_returnsOnlyMatchingAction() {
        auditRepository.save(log(UUID.randomUUID(), "PACKET", "1.1.1.1:80", ActionType.BLOCK, "dpi-engine"));
        auditRepository.save(log(UUID.randomUUID(), "PACKET", "2.2.2.2:80", ActionType.ALLOW, "dpi-engine"));

        List<AuditLog> blocked = auditRepository.findByActionTypeOrderByTimestampDesc(ActionType.BLOCK);
        assertThat(blocked).hasSize(1);
        assertThat(blocked.get(0).getActionType()).isEqualTo(ActionType.BLOCK);
    }

    @Test
    void findByEntityIdContaining_findsLogsMatchingIp() {
        auditRepository.save(log(UUID.randomUUID(), "PACKET", "5.5.5.5:443", ActionType.BLOCK, "dpi-engine"));
        auditRepository.save(log(UUID.randomUUID(), "PACKET", "6.6.6.6:80",  ActionType.ALLOW, "dpi-engine"));

        List<AuditLog> results = auditRepository.findByEntityIdContainingOrderByTimestampDesc("5.5.5.5");
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getEntityId()).contains("5.5.5.5");
    }

    @Test
    void findByTimestampBetween_returnsLogsInRange() {
        LocalDateTime now = LocalDateTime.now();
        auditRepository.save(logAt(UUID.randomUUID(), now.minusMinutes(10)));
        auditRepository.save(logAt(UUID.randomUUID(), now.minusMinutes(5)));
        auditRepository.save(logAt(UUID.randomUUID(), now.minusMinutes(1)));

        List<AuditLog> results = auditRepository.findByTimestampBetweenOrderByTimestampDesc(
                now.minusMinutes(6), now);

        assertThat(results).hasSize(2);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private AuditLog log(UUID eventId, String entityType, String entityId,
                         ActionType action, String sourceService) {
        return AuditLog.builder()
                .eventId(eventId)
                .entityType(entityType)
                .entityId(entityId)
                .actionType(action)
                .timestamp(LocalDateTime.now())
                .description("test")
                .sourceService(sourceService)
                .build();
    }

    private AuditLog logAt(UUID eventId, LocalDateTime timestamp) {
        return AuditLog.builder()
                .eventId(eventId)
                .entityType("PACKET")
                .entityId("1.2.3.4:80")
                .actionType(ActionType.ALLOW)
                .timestamp(timestamp)
                .description("test")
                .sourceService("dpi-engine")
                .build();
    }
}