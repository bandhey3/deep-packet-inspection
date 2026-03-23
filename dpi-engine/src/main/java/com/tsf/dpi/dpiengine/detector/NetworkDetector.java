package com.tsf.dpi.dpiengine.detector;

import com.tsf.dpi.common.enums.ActionType;
import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import com.tsf.dpi.dpiengine.model.InspectionPacket;
import com.tsf.dpi.dpiengine.model.InspectionResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Slf4j
@Component
public class NetworkDetector implements ThreatDetector {

    // Suspicious user agents associated with scanning/attack tools
    private static final Pattern SCANNER_UA = Pattern.compile(
            "(?i)(nmap|masscan|zmap|nikto|sqlmap|hydra|medusa|burpsuite|dirbuster|gobuster|nuclei)",
            Pattern.CASE_INSENSITIVE);

    // HTTP flood signatures — repeated identical request patterns
    private static final Pattern HTTP_FLOOD = Pattern.compile(
            "(GET|POST|HEAD)\\s+/\\s+HTTP/1\\.[01]\\r?\\n",
            Pattern.CASE_INSENSITIVE);

    // DNS tunneling — unusually long subdomain queries
    private static final Pattern DNS_TUNNEL = Pattern.compile(
            "([a-zA-Z0-9]{30,})\\.([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}");

    @Override
    public InspectionResult detect(InspectionPacket packet) {
        String payload = packet.getPayload();
        if (payload == null || payload.isBlank()) {
            return InspectionResult.clean();
        }

        // Suspicious user agent check
        if (SCANNER_UA.matcher(payload).find()) {
            log.warn("Scanner user agent detected — sourceIp: {}", packet.getSourceIp());
            return InspectionResult.builder()
                    .threatDetected(true)
                    .threatType(ThreatType.SUSPICIOUS_USER_AGENT)
                    .severity(Severity.MEDIUM)
                    .threatScore(0.65)
                    .actionTaken(ActionType.ALERT)
                    .description("Known attack tool user agent detected")
                    .build();
        }

        // DNS tunneling
        if ("DNS".equalsIgnoreCase(packet.getProtocol()) && DNS_TUNNEL.matcher(payload).find()) {
            log.warn("DNS tunneling suspected — sourceIp: {}", packet.getSourceIp());
            return InspectionResult.builder()
                    .threatDetected(true)
                    .threatType(ThreatType.DNS_TUNNELING)
                    .severity(Severity.HIGH)
                    .threatScore(0.8)
                    .actionTaken(ActionType.BLOCK)
                    .description("Abnormally long DNS subdomain — possible tunneling")
                    .build();
        }

        // HTTP flood pattern
        if (HTTP_FLOOD.matcher(payload).find()) {
            log.warn("HTTP flood pattern — sourceIp: {}", packet.getSourceIp());
            return InspectionResult.builder()
                    .threatDetected(true)
                    .threatType(ThreatType.HTTP_FLOOD)
                    .severity(Severity.HIGH)
                    .threatScore(0.75)
                    .actionTaken(ActionType.BLOCK)
                    .description("HTTP flood pattern detected")
                    .build();
        }

        return InspectionResult.clean();
    }

    @Override
    public int getPriority() { return 2; }
}