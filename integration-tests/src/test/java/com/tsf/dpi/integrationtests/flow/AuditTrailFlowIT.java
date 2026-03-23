package com.tsf.dpi.integrationtests.flow;

import com.tsf.dpi.common.dto.AuditEvent;
import com.tsf.dpi.common.dto.InspectionRequest;
import com.tsf.dpi.common.dto.InspectionResponse;
import com.tsf.dpi.common.enums.ActionType;
import com.tsf.dpi.integrationtests.config.BaseIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Tests the audit trail flow:
 *   Any inspection (clean or threat) → AuditEvent published to Kafka
 *   → audit-service consumes + saves
 *   → GET /api/audit confirms entry exists with correct action
 *
 * Also verifies IP blocking generates an audit entry via firewall-service.
 */
class AuditTrailFlowIT extends BaseIntegrationTest {

    @Test
    void cleanInspection_producesAuditEntry_withActionAllow() {
        String sourceIp = "198.51.100.10"; // TEST-NET-2

        restTemplate.postForEntity(baseUrl("/api/inspect"),
                inspectionRequest(sourceIp, "GET /index.html HTTP/1.1"),
                InspectionResponse.class);

        // wait for audit consumer to process and persist
        await().atMost(15, TimeUnit.SECONDS).untilAsserted(() -> {
            ResponseEntity<Object[]> auditLogs = restTemplate.getForEntity(
                    baseUrl("/api/audit?ip=" + sourceIp), Object[].class);
            assertThat(auditLogs.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(auditLogs.getBody()).isNotEmpty();

            // at least one entry should be ALLOW
            boolean hasAllow = java.util.Arrays.stream(auditLogs.getBody())
                    .map(o -> (Map<?, ?>) o)
                    .anyMatch(m -> "ALLOW".equals(m.get("actionType")));
            assertThat(hasAllow).isTrue();
        });
    }

    @Test
    void threatInspection_producesAuditEntry_withActionBlock() {
        String sourceIp = "198.51.100.20";

        restTemplate.postForEntity(baseUrl("/api/inspect"),
                inspectionRequest(sourceIp, "SELECT * FROM users UNION SELECT password FROM admin"),
                InspectionResponse.class);

        await().atMost(15, TimeUnit.SECONDS).untilAsserted(() -> {
            ResponseEntity<Object[]> auditLogs = restTemplate.getForEntity(
                    baseUrl("/api/audit?ip=" + sourceIp), Object[].class);
            assertThat(auditLogs.getBody()).isNotEmpty();

            boolean hasBlock = java.util.Arrays.stream(auditLogs.getBody())
                    .map(o -> (Map<?, ?>) o)
                    .anyMatch(m -> "BLOCK".equals(m.get("actionType")));
            assertThat(hasBlock).isTrue();
        });
    }

    @Test
    void auditLogs_areQueryableByEntityType() {
        // trigger an inspection to produce a PACKET audit entry
        restTemplate.postForEntity(baseUrl("/api/inspect"),
                inspectionRequest("198.51.100.30", "GET /home HTTP/1.1"),
                InspectionResponse.class);

        await().atMost(15, TimeUnit.SECONDS).untilAsserted(() -> {
            ResponseEntity<Object[]> response = restTemplate.getForEntity(
                    baseUrl("/api/audit?entityType=PACKET"), Object[].class);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(response.getBody()).isNotEmpty();

            boolean allPacket = java.util.Arrays.stream(response.getBody())
                    .map(o -> (Map<?, ?>) o)
                    .allMatch(m -> "PACKET".equals(m.get("entityType")));
            assertThat(allPacket).isTrue();
        });
    }

    @Test
    void auditLogs_areQueryableBySourceService() {
        restTemplate.postForEntity(baseUrl("/api/inspect"),
                inspectionRequest("198.51.100.40", "GET /data HTTP/1.1"),
                InspectionResponse.class);

        await().atMost(15, TimeUnit.SECONDS).untilAsserted(() -> {
            ResponseEntity<Object[]> response = restTemplate.getForEntity(
                    baseUrl("/api/audit?sourceService=dpi-engine"), Object[].class);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(response.getBody()).isNotEmpty();
        });
    }

    @Test
    void auditLog_isIdempotent_whenSameEventReceivedTwice() {
        // Publish same AuditEvent twice directly to Kafka
        AuditEvent event = AuditEvent.builder()
                .eventId(java.util.UUID.randomUUID())
                .entityType("PACKET")
                .entityId("198.51.100.50:80")
                .actionType(ActionType.ALLOW)
                .timestamp(java.time.LocalDateTime.now())
                .description("Idempotency test")
                .sourceService("integration-test")
                .build();

        kafkaTemplate.send("audit-events", "198.51.100.50", event);
        kafkaTemplate.send("audit-events", "198.51.100.50", event);

        await().atMost(10, TimeUnit.SECONDS).untilAsserted(() -> {
            ResponseEntity<Object[]> response = restTemplate.getForEntity(
                    baseUrl("/api/audit?ip=198.51.100.50"), Object[].class);

            // exactly 1 entry despite 2 publishes
            long count = java.util.Arrays.stream(response.getBody())
                    .map(o -> (Map<?, ?>) o)
                    .filter(m -> "198.51.100.50:80".equals(m.get("entityId")))
                    .count();
            assertThat(count).isEqualTo(1);
        });
    }

    private InspectionRequest inspectionRequest(String sourceIp, String payload) {
        return InspectionRequest.builder()
                .sourceIp(sourceIp)
                .destinationIp("10.0.0.1")
                .sourcePort(54321)
                .destinationPort(80)
                .protocol("HTTP")
                .payload(payload)
                .build();
    }
}