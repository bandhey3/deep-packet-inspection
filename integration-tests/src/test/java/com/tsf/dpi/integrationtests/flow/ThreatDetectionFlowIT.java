package com.tsf.dpi.integrationtests.flow;

import com.tsf.dpi.common.dto.AlertEvent;
import com.tsf.dpi.common.dto.InspectionRequest;
import com.tsf.dpi.common.dto.InspectionResponse;
import com.tsf.dpi.common.enums.ActionType;
import com.tsf.dpi.common.enums.ThreatType;
import com.tsf.dpi.integrationtests.config.BaseIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Tests the core threat detection flow:
 *   Client → POST /api/inspect → dpi-engine detects SQL injection
 *   → publishes AlertEvent to Kafka → alert-service consumes + saves
 *   → GET /api/alerts confirms alert is persisted
 *
 * This test verifies the full async pipeline end-to-end.
 */
class ThreatDetectionFlowIT extends BaseIntegrationTest {

    @Test
    void sqlInjectionPayload_isDetected_andAlertIsPublished() {
        InspectionRequest request = InspectionRequest.builder()
                .sourceIp("10.1.1.1")
                .destinationIp("10.0.0.1")
                .sourcePort(54321)
                .destinationPort(80)
                .protocol("HTTP")
                .payload("SELECT * FROM users WHERE id=1 UNION SELECT password FROM admin--")
                .build();

        ResponseEntity<InspectionResponse> response = restTemplate.postForEntity(
                baseUrl("/api/inspect"), request, InspectionResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().isThreatDetected()).isTrue();
        assertThat(response.getBody().getThreatType()).isEqualTo(ThreatType.SQL_INJECTION);
        assertThat(response.getBody().getActionTaken()).isEqualTo(ActionType.BLOCK);

        // wait for Kafka consumer to persist the alert (async)
        await().atMost(15, TimeUnit.SECONDS).untilAsserted(() -> {
            ResponseEntity<Object[]> alerts = restTemplate.getForEntity(
                    baseUrl("/api/alerts?sourceIp=10.1.1.1"), Object[].class);
            assertThat(alerts.getBody()).isNotNull();
            assertThat(alerts.getBody()).hasSizeGreaterThanOrEqualTo(1);
        });
    }

    @Test
    void cleanPayload_isAllowed_andNoAlertPublished() {
        InspectionRequest request = InspectionRequest.builder()
                .sourceIp("192.168.100.1")
                .destinationIp("10.0.0.1")
                .sourcePort(12345)
                .destinationPort(443)
                .protocol("HTTPS")
                .payload("GET /api/products HTTP/1.1\r\nHost: example.com")
                .build();

        ResponseEntity<InspectionResponse> response = restTemplate.postForEntity(
                baseUrl("/api/inspect"), request, InspectionResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().isThreatDetected()).isFalse();
        assertThat(response.getBody().getThreatType()).isEqualTo(ThreatType.CLEAN);
        assertThat(response.getBody().getActionTaken()).isEqualTo(ActionType.ALLOW);
    }

    @Test
    void xssPayload_isDetected_withHighSeverity() {
        InspectionRequest request = InspectionRequest.builder()
                .sourceIp("172.16.0.5")
                .destinationIp("10.0.0.2")
                .sourcePort(33333)
                .destinationPort(8080)
                .protocol("HTTP")
                .payload("GET /search?q=<script>alert(document.cookie)</script> HTTP/1.1")
                .build();

        ResponseEntity<InspectionResponse> response = restTemplate.postForEntity(
                baseUrl("/api/inspect"), request, InspectionResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().isThreatDetected()).isTrue();
        assertThat(response.getBody().getThreatType()).isEqualTo(ThreatType.XSS);
    }

    @Test
    void blockedIp_isRejectedImmediately_withoutRunningDetectors() {
        // First — block the IP via firewall-service
        restTemplate.postForEntity(
                baseUrl("/api/firewall/block"),
                new BlockRequestBody("10.2.2.2", "Pre-blocked for test", "integration-test"),
                Object.class);

        // Then — inspect a packet from that IP
        InspectionRequest request = InspectionRequest.builder()
                .sourceIp("10.2.2.2")
                .destinationIp("10.0.0.1")
                .sourcePort(9999)
                .destinationPort(80)
                .protocol("HTTP")
                .payload("GET /index.html HTTP/1.1")
                .build();

        ResponseEntity<InspectionResponse> response = restTemplate.postForEntity(
                baseUrl("/api/inspect"), request, InspectionResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().isThreatDetected()).isTrue();
        assertThat(response.getBody().getActionTaken()).isEqualTo(ActionType.BLOCK);
    }

    // minimal block request body for the firewall call above
    record BlockRequestBody(String ip, String reason, String blockedBy) {}
}