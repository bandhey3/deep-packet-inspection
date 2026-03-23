package com.tsf.dpi.dpiengine.service;

import com.tsf.dpi.common.enums.ActionType;
import com.tsf.dpi.common.enums.ThreatType;
import com.tsf.dpi.dpiengine.client.SignatureClient;
import com.tsf.dpi.dpiengine.client.dto.SignatureMatchRequest;
import com.tsf.dpi.dpiengine.client.dto.SignatureMatchResponse;
import com.tsf.dpi.dpiengine.model.InspectionPacket;
import com.tsf.dpi.dpiengine.model.InspectionResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class SignatureScanService {

    private final SignatureClient signatureClient;

    /**
     * Calls signature-service to check the packet payload against stored rules.
     * Returns clean result if no signature matches or service is unavailable (fallback).
     */
    public InspectionResult scan(InspectionPacket packet) {
        if (packet.getPayload() == null || packet.getPayload().isBlank()) {
            return InspectionResult.clean();
        }

        SignatureMatchRequest request = SignatureMatchRequest.builder()
                .payload(packet.getPayload())
                .protocol(packet.getProtocol())
                .sourceIp(packet.getSourceIp())
                .destinationIp(packet.getDestinationIp())
                .build();

        SignatureMatchResponse response = signatureClient.match(request);

        if (!response.isMatched() || response.getThreatType() == ThreatType.CLEAN) {
            return InspectionResult.clean();
        }

        log.info("Signature match — rule: '{}', type: {}, severity: {}",
                response.getMatchedRuleName(), response.getThreatType(), response.getSeverity());

        return InspectionResult.builder()
                .threatDetected(true)
                .threatType(response.getThreatType())
                .severity(response.getSeverity())
                .threatScore(0.85)
                .actionTaken(ActionType.BLOCK)
                .matchedRule(response.getMatchedRuleName())
                .description("Signature rule matched: " + response.getMatchedRuleName())
                .build();
    }
}