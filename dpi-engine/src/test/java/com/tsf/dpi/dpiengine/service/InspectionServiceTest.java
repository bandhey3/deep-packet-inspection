package com.tsf.dpi.dpiengine.service;

import com.tsf.dpi.common.dto.RateLimitResponse;
import com.tsf.dpi.common.enums.ActionType;
import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import com.tsf.dpi.dpiengine.client.FirewallClient;
import com.tsf.dpi.dpiengine.client.RateLimiterClient;
import com.tsf.dpi.dpiengine.detector.ThreatDetector;
import com.tsf.dpi.dpiengine.client.dto.IpCheckResponse;
import com.tsf.dpi.dpiengine.client.dto.RateLimitRequest;
import com.tsf.dpi.dpiengine.model.InspectionPacket;
import com.tsf.dpi.dpiengine.model.InspectionResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InspectionServiceTest {

    @Mock
    FirewallClient firewallClient;
    @Mock
    RateLimiterClient rateLimiterClient;
    @Mock SignatureScanService signatureScanService;
    @Mock AnomalyDetectionService anomalyDetectionService;
    @Mock ThreatScoringService threatScoringService;
    @Mock KafkaTemplate<String, Object> kafkaTemplate;
    @Mock
    ThreatDetector detector;

    InspectionService inspectionService;

    @BeforeEach
    void setUp() {
        when(detector.getPriority()).thenReturn(1);
        inspectionService = new InspectionService(
                List.of(detector),
                signatureScanService,
                anomalyDetectionService,
                threatScoringService,
                firewallClient,
                rateLimiterClient,
                kafkaTemplate
        );
    }

    @Test
    void inspect_blocksPacket_whenIpIsOnBlocklist() {
        when(firewallClient.checkIp("1.2.3.4"))
                .thenReturn(IpCheckResponse.builder()
                        .ip("1.2.3.4").blocked(true).reason("DDoS").build());

        var packet = buildPacket("1.2.3.4", "clean payload");
        var response = inspectionService.inspect(packet);

        assertThat(response.isThreatDetected()).isTrue();
        assertThat(response.getActionTaken()).isEqualTo(ActionType.BLOCK);
        verify(kafkaTemplate, atLeastOnce()).send(any(), any(), any());
        verify(detector, never()).detect(any());
    }

    @Test
    void inspect_blocksPacket_whenRateLimitExceeded() {
        when(firewallClient.checkIp(any()))
                .thenReturn(IpCheckResponse.builder().blocked(false).build());
        when(rateLimiterClient.checkLimit(any(RateLimitRequest.class)))
                .thenReturn(RateLimitResponse.builder()
                        .allowed(false).remainingRequests(0).build());

        var packet = buildPacket("2.2.2.2", "payload");
        var response = inspectionService.inspect(packet);

        assertThat(response.isThreatDetected()).isTrue();
        assertThat(response.getThreatType()).isEqualTo(ThreatType.DDOS);
        verify(detector, never()).detect(any());
    }

    @Test
    void inspect_returnsClean_whenNoPipelineMatchesAnything() {
        when(firewallClient.checkIp(any()))
                .thenReturn(IpCheckResponse.builder().blocked(false).build());
        when(rateLimiterClient.checkLimit(any()))
                .thenReturn(RateLimitResponse.builder().allowed(true).remainingRequests(99).build());
        when(detector.detect(any())).thenReturn(InspectionResult.clean());
        when(signatureScanService.scan(any())).thenReturn(InspectionResult.clean());
        when(anomalyDetectionService.detect(any())).thenReturn(InspectionResult.clean());
        when(threatScoringService.score(any())).thenAnswer(inv -> inv.getArgument(0));

        var response = inspectionService.inspect(buildPacket("3.3.3.3", "GET /index.html"));

        assertThat(response.isThreatDetected()).isFalse();
        assertThat(response.getThreatType()).isEqualTo(ThreatType.CLEAN);
    }

    @Test
    void inspect_publishesThreatEvent_whenThreatDetected() {
        when(firewallClient.checkIp(any()))
                .thenReturn(IpCheckResponse.builder().blocked(false).build());
        when(rateLimiterClient.checkLimit(any()))
                .thenReturn(RateLimitResponse.builder().allowed(true).remainingRequests(50).build());

        var threat = InspectionResult.builder()
                .threatDetected(true)
                .threatType(ThreatType.SQL_INJECTION)
                .severity(Severity.HIGH)
                .threatScore(0.9)
                .actionTaken(ActionType.BLOCK)
                .description("SQL injection detected")
                .build();

        when(detector.detect(any())).thenReturn(threat);
        when(threatScoringService.score(any())).thenReturn(threat);

        inspectionService.inspect(buildPacket("4.4.4.4", "SELECT * FROM users"));

        // two Kafka events: threat + audit
        verify(kafkaTemplate, times(2)).send(any(), any(), any());
    }

    @Test
    void inspect_callsAutoBlock_forHighSeverityThreat() {
        when(firewallClient.checkIp(any()))
                .thenReturn(IpCheckResponse.builder().blocked(false).build());
        when(rateLimiterClient.checkLimit(any()))
                .thenReturn(RateLimitResponse.builder().allowed(true).remainingRequests(50).build());

        var threat = InspectionResult.builder()
                .threatDetected(true)
                .threatType(ThreatType.SQL_INJECTION)
                .severity(Severity.CRITICAL)
                .threatScore(0.95)
                .actionTaken(ActionType.BLOCK)
                .description("SQL injection")
                .build();

        when(detector.detect(any())).thenReturn(threat);
        when(threatScoringService.score(any())).thenReturn(threat);

        inspectionService.inspect(buildPacket("5.5.5.5", "UNION SELECT"));

        verify(firewallClient).blockIp(any());
    }

    private InspectionPacket buildPacket(String sourceIp, String payload) {
        return InspectionPacket.builder()
                .sourceIp(sourceIp)
                .destinationIp("10.0.0.1")
                .sourcePort(12345)
                .destinationPort(80)
                .protocol("HTTP")
                .payload(payload)
                .build();
    }
}