package com.tsf.dpi.dpiengine.service;

import com.tsf.dpi.common.enums.ActionType;
import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import com.tsf.dpi.dpiengine.model.InspectionPacket;
import com.tsf.dpi.dpiengine.model.InspectionResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Set;

@Slf4j
@Service
public class AnomalyDetectionService {

    // Ports that should only receive specific protocols
    private static final Set<Integer> HTTP_ONLY_PORTS  = Set.of(80, 8080, 8443);
    private static final Set<Integer> HTTPS_ONLY_PORTS = Set.of(443, 8443);

    private static final int MAX_PAYLOAD_SIZE = 65535;
    private static final int SUSPICIOUS_SIZE  = 32768;

    /**
     * Detects structural anomalies that don't match known attack patterns
     * but deviate from expected protocol behaviour.
     */
    public InspectionResult detect(InspectionPacket packet) {

        // Oversized payload
        if (packet.getPayload() != null
                && packet.getPayload().length() > SUSPICIOUS_SIZE) {
            log.warn("Oversized payload ({} bytes) — sourceIp: {}",
                    packet.getPayload().length(), packet.getSourceIp());
            return InspectionResult.builder()
                    .threatDetected(true)
                    .threatType(ThreatType.PROTOCOL_ANOMALY)
                    .severity(Severity.MEDIUM)
                    .threatScore(0.55)
                    .actionTaken(ActionType.ALERT)
                    .description("Payload size " + packet.getPayload().length()
                            + " bytes exceeds normal threshold")
                    .build();
        }

        // Protocol mismatch — non-HTTP traffic on HTTP port
        if (packet.getDestinationPort() != null
                && packet.getProtocol() != null
                && HTTP_ONLY_PORTS.contains(packet.getDestinationPort())
                && !packet.getProtocol().equalsIgnoreCase("HTTP")
                && !packet.getProtocol().equalsIgnoreCase("HTTPS")) {
            log.warn("Protocol mismatch — port: {}, protocol: {}, sourceIp: {}",
                    packet.getDestinationPort(), packet.getProtocol(), packet.getSourceIp());
            return InspectionResult.builder()
                    .threatDetected(true)
                    .threatType(ThreatType.PROTOCOL_ANOMALY)
                    .severity(Severity.MEDIUM)
                    .threatScore(0.6)
                    .actionTaken(ActionType.ALERT)
                    .description("Unexpected protocol '" + packet.getProtocol()
                            + "' on port " + packet.getDestinationPort())
                    .build();
        }

        return InspectionResult.clean();
    }
}