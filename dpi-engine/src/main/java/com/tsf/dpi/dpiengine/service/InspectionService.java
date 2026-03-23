package com.tsf.dpi.dpiengine.service;

import com.tsf.dpi.common.dto.AlertEvent;
import com.tsf.dpi.common.dto.AuditEvent;
import com.tsf.dpi.common.dto.InspectionResponse;
import com.tsf.dpi.common.dto.RateLimitResponse;
import com.tsf.dpi.common.enums.ActionType;
import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import com.tsf.dpi.dpiengine.client.FirewallClient;
import com.tsf.dpi.dpiengine.client.RateLimiterClient;
import com.tsf.dpi.dpiengine.client.dto.BlockRequest;
import com.tsf.dpi.dpiengine.client.dto.RateLimitRequest;
import com.tsf.dpi.dpiengine.detector.ThreatDetector;
import com.tsf.dpi.dpiengine.model.InspectionPacket;
import com.tsf.dpi.dpiengine.model.InspectionResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class InspectionService {

    private final List<ThreatDetector> detectors;
    private final SignatureScanService signatureScanService;
    private final AnomalyDetectionService anomalyDetectionService;
    private final ThreatScoringService threatScoringService;
    private final FirewallClient firewallClient;
    private final RateLimiterClient rateLimiterClient;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${kafka.topics.threat:dpi-threat-events}")
    private String threatTopic;

    @Value("${kafka.topics.audit:audit-events}")
    private String auditTopic;

    @Value("${inspection.block-on-rate-limit:true}")
    private boolean blockOnRateLimit;

    public InspectionService(List<ThreatDetector> detectors,
                             SignatureScanService signatureScanService,
                             AnomalyDetectionService anomalyDetectionService,
                             ThreatScoringService threatScoringService,
                             FirewallClient firewallClient,
                             RateLimiterClient rateLimiterClient,
                             KafkaTemplate<String, Object> kafkaTemplate) {
        this.detectors = detectors.stream()
                .sorted(Comparator.comparingInt(ThreatDetector::getPriority))
                .toList();
        this.signatureScanService    = signatureScanService;
        this.anomalyDetectionService = anomalyDetectionService;
        this.threatScoringService    = threatScoringService;
        this.firewallClient          = firewallClient;
        this.rateLimiterClient       = rateLimiterClient;
        this.kafkaTemplate           = kafkaTemplate;
    }

    /**
     * Runs the full inspection pipeline and returns immediately.
     * Kafka publishing and IP blocking happen AFTER the response
     * is built — on a separate async thread — so the caller
     * never waits for Kafka.
     */
    public InspectionResponse inspect(InspectionPacket packet) {
        log.info("Inspecting packet — src: {} dst: {}",
                packet.getSourceIp(), packet.getDestinationIp());

        // ── Step 1: Firewall check ────────────────────────────────────────────
        var ipCheck = firewallClient.checkIp(packet.getSourceIp());
        if (ipCheck.isBlocked()) {
            log.info("Blocked — IP {} is blocklisted: {}", packet.getSourceIp(), ipCheck.getReason());
            InspectionResult result = InspectionResult.builder()
                    .threatDetected(true)
                    .threatType(ThreatType.UNKNOWN)
                    .severity(Severity.HIGH)
                    .threatScore(1.0)
                    .actionTaken(ActionType.BLOCK)
                    .description("Source IP is blocklisted: " + ipCheck.getReason())
                    .build();
            publishEventsAsync(packet, result);
            return buildResponse(result);
        }

        // ── Step 2: Rate limit check ──────────────────────────────────────────
        RateLimitResponse rateLimit = rateLimiterClient.checkLimit(
                RateLimitRequest.builder()
                        .ip(packet.getSourceIp())
                        .endpoint("/api/inspect")
                        .build());

        if (!rateLimit.isAllowed() && blockOnRateLimit) {
            log.warn("Rate limit exceeded — src: {}", packet.getSourceIp());
            InspectionResult result = InspectionResult.builder()
                    .threatDetected(true)
                    .threatType(ThreatType.DDOS)
                    .severity(Severity.HIGH)
                    .threatScore(0.8)
                    .actionTaken(ActionType.BLOCK)
                    .description("Rate limit exceeded — possible DDoS")
                    .build();
            publishEventsAsync(packet, result);
            return buildResponse(result);
        }

        // ── Steps 3–5: Detection pipeline ────────────────────────────────────
        InspectionResult result = runDetectionPipeline(packet);

        // ── Step 6: Score normalisation ───────────────────────────────────────
        result = threatScoringService.score(result);

        // ── Build response FIRST — publish to Kafka after ─────────────────────
        // This ensures the HTTP response is returned immediately.
        // Kafka publishing and auto-block happen on a background thread.
        InspectionResponse response = buildResponse(result);
        publishEventsAsync(packet, result);

        return response;
    }

    // ── Async post-response actions ───────────────────────────────────────────

    /**
     * Runs on a separate thread AFTER the HTTP response is already returned.
     * Kafka publish and auto-block never delay the caller.
     */
    @Async
    public void publishEventsAsync(InspectionPacket packet, InspectionResult result) {
        try {
            if (result.isThreatDetected()) {
                publishThreatEvent(packet, result);
                publishAuditEvent(packet, result.getActionTaken(), result.getDescription());
                if (shouldAutoBlock(result)) {
                    autoBlockIp(packet.getSourceIp(), result);
                }
            } else {
                publishAuditEvent(packet, ActionType.ALLOW, "Clean packet — no threat detected");
            }
        } catch (Exception e) {
            log.error("Async post-processing failed for {}: {}", packet.getSourceIp(), e.getMessage());
        }
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private InspectionResult runDetectionPipeline(InspectionPacket packet) {
        for (ThreatDetector detector : detectors) {
            InspectionResult result = detector.detect(packet);
            if (result.isThreatDetected()) {
                log.debug("Detector {} fired — type: {}",
                        detector.getClass().getSimpleName(), result.getThreatType());
                return result;
            }
        }
        InspectionResult sigResult = signatureScanService.scan(packet);
        if (sigResult.isThreatDetected()) return sigResult;

        InspectionResult anomalyResult = anomalyDetectionService.detect(packet);
        if (anomalyResult.isThreatDetected()) return anomalyResult;

        return InspectionResult.clean();
    }

    private boolean shouldAutoBlock(InspectionResult result) {
        return result.getActionTaken() == ActionType.BLOCK
                && (result.getSeverity() == Severity.CRITICAL
                    || result.getSeverity() == Severity.HIGH);
    }

    private void autoBlockIp(String ip, InspectionResult result) {
        try {
            firewallClient.blockIp(BlockRequest.builder()
                    .ip(ip)
                    .reason(result.getThreatType() + ": " + result.getDescription())
                    .blockedBy("dpi-engine")
                    .build());
            log.info("Auto-blocked IP {} — reason: {}", ip, result.getThreatType());
        } catch (Exception e) {
            log.error("Failed to auto-block IP {}: {}", ip, e.getMessage());
        }
    }

    private void publishThreatEvent(InspectionPacket packet, InspectionResult result) {
        AlertEvent event = AlertEvent.builder()
                .alertId(UUID.randomUUID())
                .sourceIp(packet.getSourceIp())
                .destinationIp(packet.getDestinationIp())
                .threatType(result.getThreatType())
                .severity(result.getSeverity())
                .description(result.getDescription())
                .detectedAt(LocalDateTime.now())
                .build();

        kafkaTemplate.send(threatTopic, packet.getSourceIp(), event);
        log.debug("Published AlertEvent — type: {}", result.getThreatType());
    }

    private void publishAuditEvent(InspectionPacket packet,
                                   ActionType action, String description) {
        AuditEvent event = AuditEvent.builder()
                .eventId(UUID.randomUUID())
                .entityType("PACKET")
                .entityId(packet.getSourceIp() + ":" + packet.getSourcePort())
                .actionType(action)
                .timestamp(LocalDateTime.now())
                .description(description)
                .sourceService("dpi-engine")
                .build();

        kafkaTemplate.send(auditTopic, packet.getSourceIp(), event);
    }

    private InspectionResponse buildResponse(InspectionResult result) {
        return InspectionResponse.builder()
                .threatDetected(result.isThreatDetected())
                .threatType(result.getThreatType())
                .severity(result.getSeverity())
                .threatScore(result.getThreatScore())
                .actionTaken(result.getActionTaken())
                .processedAt(result.getProcessedAt())
                .build();
    }
}