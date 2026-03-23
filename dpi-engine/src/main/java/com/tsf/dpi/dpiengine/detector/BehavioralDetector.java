package com.tsf.dpi.dpiengine.detector;

import com.tsf.dpi.common.enums.ActionType;
import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import com.tsf.dpi.dpiengine.model.InspectionPacket;
import com.tsf.dpi.dpiengine.model.InspectionResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.regex.Pattern;

@Slf4j
@Component
public class BehavioralDetector implements ThreatDetector {

    // Well-known privileged / admin ports — scanning these is suspicious
    private static final Set<Integer> SENSITIVE_PORTS = Set.of(
            22, 23, 25, 53, 110, 143, 389, 443, 445, 1433, 1521, 3306, 3389, 5432, 5900, 6379, 27017
    );

    // Brute-force indicators in HTTP payloads — repeated auth failures
    private static final Pattern BRUTE_FORCE = Pattern.compile(
            "(invalid\\s+(password|credentials|login)|authentication\\s+failed|" +
                    "unauthorized|403\\s+forbidden|401\\s+unauthorized)",
            Pattern.CASE_INSENSITIVE);

    // Botnet C2 communication patterns
    private static final Pattern BOTNET = Pattern.compile(
            "(cmd\\.exe|powershell\\.exe|/bin/sh|/bin/bash)" +
                    "|(\\b(wget|curl)\\b.*\\b(http|https)://[0-9]{1,3}\\.[0-9]{1,3})",
            Pattern.CASE_INSENSITIVE);

    @Override
    public InspectionResult detect(InspectionPacket packet) {

        // Port scan — connection to multiple sensitive ports from same source
        if (packet.getDestinationPort() != null
                && SENSITIVE_PORTS.contains(packet.getDestinationPort())
                && isInternalScan(packet)) {
            log.warn("Port scan suspected — sourceIp: {}, destPort: {}",
                    packet.getSourceIp(), packet.getDestinationPort());
            return InspectionResult.builder()
                    .threatDetected(true)
                    .threatType(ThreatType.PORT_SCAN)
                    .severity(Severity.MEDIUM)
                    .threatScore(0.6)
                    .actionTaken(ActionType.ALERT)
                    .description("Connection to sensitive port " + packet.getDestinationPort()
                            + " from external source")
                    .build();
        }

        String payload = packet.getPayload();
        if (payload == null || payload.isBlank()) {
            return InspectionResult.clean();
        }

        // Brute force
        if (BRUTE_FORCE.matcher(payload).find()) {
            log.warn("Brute force pattern — sourceIp: {}", packet.getSourceIp());
            return InspectionResult.builder()
                    .threatDetected(true)
                    .threatType(ThreatType.BRUTE_FORCE)
                    .severity(Severity.HIGH)
                    .threatScore(0.75)
                    .actionTaken(ActionType.BLOCK)
                    .description("Brute force authentication pattern detected")
                    .build();
        }

        // Botnet C2
        if (BOTNET.matcher(payload).find()) {
            log.warn("Botnet C2 pattern — sourceIp: {}", packet.getSourceIp());
            return InspectionResult.builder()
                    .threatDetected(true)
                    .threatType(ThreatType.BOTNET_TRAFFIC)
                    .severity(Severity.CRITICAL)
                    .threatScore(0.95)
                    .actionTaken(ActionType.BLOCK)
                    .description("Botnet command-and-control communication pattern")
                    .build();
        }

        return InspectionResult.clean();
    }

    // Heuristic: if source is not RFC-1918 private range, it's external
    private boolean isInternalScan(InspectionPacket packet) {
        String src = packet.getSourceIp();
        if (src == null) return false;
        return !src.startsWith("10.")
                && !src.startsWith("192.168.")
                && !src.startsWith("172.");
    }

    @Override
    public int getPriority() { return 3; }
}