package com.tsf.dpi.dpiengine.client;

import com.tsf.dpi.common.enums.ThreatType;
import com.tsf.dpi.dpiengine.client.dto.SignatureMatchRequest;
import com.tsf.dpi.dpiengine.client.dto.SignatureMatchResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class SignatureClientFallback implements SignatureClient {

    @Override
    public SignatureMatchResponse match(SignatureMatchRequest request) {
        log.warn("SignatureClient fallback — signature-service unavailable, defaulting to CLEAN");
        return SignatureMatchResponse.builder()
                .matched(false)
                .threatType(ThreatType.CLEAN)
                .build();
    }
}