package com.tsf.dpi.dpiengine.client;

import com.tsf.dpi.common.dto.RateLimitResponse;
import com.tsf.dpi.dpiengine.client.dto.RateLimitRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class RateLimiterClientFallback implements RateLimiterClient {

    @Override
    public RateLimitResponse checkLimit(RateLimitRequest request) {
        log.warn("RateLimiterClient fallback — rate-limiter-service unavailable, allowing request");
        // fail-open: allow traffic rather than block everything when limiter is down
        return RateLimitResponse.builder()
                .allowed(true)
                .remainingRequests(1)
                .resetTimeInSeconds(60)
                .build();
    }
}