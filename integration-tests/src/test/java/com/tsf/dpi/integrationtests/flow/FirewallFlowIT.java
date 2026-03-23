package com.tsf.dpi.integrationtests.flow;

import com.tsf.dpi.common.dto.InspectionRequest;
import com.tsf.dpi.common.dto.InspectionResponse;
import com.tsf.dpi.common.enums.ActionType;
import com.tsf.dpi.integrationtests.config.BaseIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests firewall block/unblock lifecycle:
 *   Block IP → inspect from blocked IP → verify blocked immediately
 *   Unblock IP → inspect again → verify allowed
 *   Also verifies GET /api/firewall/blocked returns accurate list.
 */
class FirewallFlowIT extends BaseIntegrationTest {

    private static final String BLOCKED_IP = "192.0.2.50"; // TEST-NET-1

    @Test
    void blockedIp_isRejectedByDpiEngine_withoutInspection() {
        // Block the IP
        ResponseEntity<Object> blockResponse = restTemplate.postForEntity(
                baseUrl("/api/firewall/block"),
                Map.of("ip", BLOCKED_IP, "reason", "IT test block", "blockedBy", "integration-test"),
                Object.class);
        assertThat(blockResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        // Inspect a clean packet from blocked IP
        InspectionRequest request = InspectionRequest.builder()
                .sourceIp(BLOCKED_IP)
                .destinationIp("10.0.0.1")
                .sourcePort(11111)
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

    @Test
    void unblockedIp_isAllowed_afterRemovingBlock() {
        String ip = "192.0.2.51";

        // Block
        restTemplate.postForEntity(baseUrl("/api/firewall/block"),
                Map.of("ip", ip, "reason", "temp block", "blockedBy", "integration-test"),
                Object.class);

        // Verify blocked
        ResponseEntity<InspectionResponse> blocked = restTemplate.postForEntity(
                baseUrl("/api/inspect"),
                InspectionRequest.builder()
                        .sourceIp(ip).destinationIp("10.0.0.1")
                        .sourcePort(9999).destinationPort(80)
                        .protocol("HTTP").payload("GET / HTTP/1.1")
                        .build(),
                InspectionResponse.class);
        assertThat(blocked.getBody().isThreatDetected()).isTrue();

        // Unblock
        restTemplate.delete(baseUrl("/api/firewall/unblock/" + ip));

        // Verify now allowed
        ResponseEntity<InspectionResponse> allowed = restTemplate.postForEntity(
                baseUrl("/api/inspect"),
                InspectionRequest.builder()
                        .sourceIp(ip).destinationIp("10.0.0.1")
                        .sourcePort(9999).destinationPort(80)
                        .protocol("HTTP").payload("GET / HTTP/1.1")
                        .build(),
                InspectionResponse.class);
        assertThat(allowed.getBody().isThreatDetected()).isFalse();
        assertThat(allowed.getBody().getActionTaken()).isEqualTo(ActionType.ALLOW);
    }

    @Test
    void getActiveBlocks_returnsOnlyActiveEntries() {
        // Block two IPs
        restTemplate.postForEntity(baseUrl("/api/firewall/block"),
                Map.of("ip", "192.0.2.60", "reason", "test1", "blockedBy", "it"),
                Object.class);
        restTemplate.postForEntity(baseUrl("/api/firewall/block"),
                Map.of("ip", "192.0.2.61", "reason", "test2", "blockedBy", "it"),
                Object.class);

        // Unblock one
        restTemplate.delete(baseUrl("/api/firewall/unblock/192.0.2.61"));

        // Verify only one active
        ResponseEntity<Object[]> response = restTemplate.getForEntity(
                baseUrl("/api/firewall/blocked"), Object[].class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        boolean all192060 = java.util.Arrays.stream(response.getBody())
                .map(o -> (Map<?, ?>) o)
                .filter(m -> Boolean.TRUE.equals(m.get("active")))
                .anyMatch(m -> "192.0.2.60".equals(m.get("ip")));
        assertThat(all192060).isTrue();

        boolean no192061active = java.util.Arrays.stream(response.getBody())
                .map(o -> (Map<?, ?>) o)
                .filter(m -> "192.0.2.61".equals(m.get("ip")))
                .noneMatch(m -> Boolean.TRUE.equals(m.get("active")));
        assertThat(no192061active).isTrue();
    }
}