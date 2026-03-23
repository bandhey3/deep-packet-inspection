package com.tsf.dpi.dpiengine.detector;

import com.tsf.dpi.common.enums.ActionType;
import com.tsf.dpi.common.enums.Severity;
import com.tsf.dpi.common.enums.ThreatType;
import com.tsf.dpi.dpiengine.model.InspectionPacket;
import com.tsf.dpi.dpiengine.model.InspectionResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.regex.Pattern;

@Slf4j
@Component
public class InjectionDetector implements ThreatDetector {

    // Compiled once at startup — never recompile on each request
    private static final Map<ThreatType, Pattern> PATTERNS = Map.of(
            ThreatType.SQL_INJECTION,
            Pattern.compile(
                    "(\\b(select|union|insert|update|delete|drop|truncate|exec|execute)\\b.*\\b(from|into|where|table)\\b)" +
                            "|(--|;|'\\s*(or|and)\\s*')|(\\/\\*.*\\*\\/)",
                    Pattern.CASE_INSENSITIVE | Pattern.DOTALL),

            ThreatType.XSS,
            Pattern.compile(
                    "<script[^>]*>|javascript:|on\\w+\\s*=|<iframe|<object|<embed|<svg.*on\\w+",
                    Pattern.CASE_INSENSITIVE),

            ThreatType.COMMAND_INJECTION,
            Pattern.compile(
                    "(;|\\||&&|`|\\$\\()\\s*(ls|cat|rm|wget|curl|chmod|bash|sh|python|perl|ruby)",
                    Pattern.CASE_INSENSITIVE),

            ThreatType.PATH_TRAVERSAL,
            Pattern.compile(
                    "(\\.\\./|\\.\\.\\\\/|%2e%2e%2f|%252e%252e%252f)",
                    Pattern.CASE_INSENSITIVE)
    );

    @Override
    public InspectionResult detect(InspectionPacket packet) {
        if (packet.getPayload() == null || packet.getPayload().isBlank()) {
            return InspectionResult.clean();
        }

        for (Map.Entry<ThreatType, Pattern> entry : PATTERNS.entrySet()) {
            if (entry.getValue().matcher(packet.getPayload()).find()) {
                ThreatType type = entry.getKey();
                log.warn("Injection detected — type: {}, sourceIp: {}", type, packet.getSourceIp());

                return InspectionResult.builder()
                        .threatDetected(true)
                        .threatType(type)
                        .severity(Severity.HIGH)
                        .threatScore(0.9)
                        .actionTaken(ActionType.BLOCK)
                        .description(type.name() + " pattern detected in payload")
                        .build();
            }
        }
        return InspectionResult.clean();
    }

    @Override
    public int getPriority() { return 1; }
}