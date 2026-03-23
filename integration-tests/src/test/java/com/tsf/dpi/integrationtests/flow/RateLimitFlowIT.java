package com.tsf.dpi.integrationtests.flow;

import com.tsf.dpi.common.dto.InspectionRequest;
import com.tsf.dpi.common.dto.InspectionResponse;
import com.tsf.dpi.common.enums.ActionType;
import com.tsf.dpi.common.enums.ThreatType;
import com.tsf.dpi.integrationtests.config.BaseIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Tests the rate limiting flow:
 *   N requests allowed → N+1 is blocked with DDOS threatType
 *   Window expires → requests allowed again
 *
 * Uses a small window (2s) and low limit (3 requests) overridden
 * via @TestPropertySource so the test runs in seconds, not minutes.
 */
@TestPropertySource(properties = {
        "rate-limiter.window-size-seconds=2",
        "rate-limiter.max-requests=3"
})
class RateLimitFlowIT extends BaseIntegrationTest {

    private static final String TEST_IP = "203.0.113.99";  // TEST-NET-3, safe for tests

    @Test
    void rateLimiter_blocksRequest_afterLimitExceeded() {
        InspectionRequest request = InspectionRequest.builder()
                .sourceIp(TEST_IP)
                .destinationIp("10.0.0.1")
                .sourcePort(11111)
                .destinationPort(80)
                .protocol("HTTP")
                .payload("GET /api/data HTTP/1.1")
                .build();

        // send 3 requests — all should be allowed
        for (int i = 0; i < 3; i++) {
            ResponseEntity<InspectionResponse> response = restTemplate.postForEntity(
                    baseUrl("/api/inspect"), request, InspectionResponse.class);
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(response.getBody().isThreatDetected()).isFalse();
        }

        // 4th request — should be blocked as DDoS
        ResponseEntity<InspectionResponse> blocked = restTemplate.postForEntity(
                baseUrl("/api/inspect"), request, InspectionResponse.class);

        assertThat(blocked.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(blocked.getBody().isThreatDetected()).isTrue();
        assertThat(blocked.getBody().getThreatType()).isEqualTo(ThreatType.DDOS);
        assertThat(blocked.getBody().getActionTaken()).isEqualTo(ActionType.BLOCK);
    }

    @Test
    void rateLimiter_allowsAgain_afterWindowExpires() throws InterruptedException {
        InspectionRequest request = InspectionRequest.builder()
                .sourceIp("203.0.113.100")
                .destinationIp("10.0.0.1")
                .sourcePort(22222)
                .destinationPort(80)
                .protocol("HTTP")
                .payload("GET /api/data HTTP/1.1")
                .build();

        // exhaust the limit
        for (int i = 0; i < 3; i++) {
            restTemplate.postForEntity(baseUrl("/api/inspect"), request, InspectionResponse.class);
        }

        // verify blocked
        ResponseEntity<InspectionResponse> blocked = restTemplate.postForEntity(
                baseUrl("/api/inspect"), request, InspectionResponse.class);
        assertThat(blocked.getBody().getThreatType()).isEqualTo(ThreatType.DDOS);

        // wait for 2-second window to expire
        Thread.sleep(2100);

        // should be allowed again
        ResponseEntity<InspectionResponse> allowed = restTemplate.postForEntity(
                baseUrl("/api/inspect"), request, InspectionResponse.class);
        assertThat(allowed.getBody().isThreatDetected()).isFalse();
        assertThat(allowed.getBody().getActionTaken()).isEqualTo(ActionType.ALLOW);
    }

    @Test
    void rateLimiter_tracksIpsIndependently() {
        // exhaust limit for IP A
        for (int i = 0; i < 4; i++) {
            restTemplate.postForEntity(baseUrl("/api/inspect"),
                    requestFor("203.0.113.101"), InspectionResponse.class);
        }

        // IP B should still be allowed regardless
        ResponseEntity<InspectionResponse> ipBResponse = restTemplate.postForEntity(
                baseUrl("/api/inspect"),
                requestFor("203.0.113.102"), InspectionResponse.class);

        assertThat(ipBResponse.getBody().getActionTaken()).isEqualTo(ActionType.ALLOW);
    }

    private InspectionRequest requestFor(String sourceIp) {
        return InspectionRequest.builder()
                .sourceIp(sourceIp)
                .destinationIp("10.0.0.1")
                .sourcePort(33333)
                .destinationPort(80)
                .protocol("HTTP")
                .payload("GET /api/data HTTP/1.1")
                .build();
    }
}