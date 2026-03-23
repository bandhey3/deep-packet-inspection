package com.tsf.dpi.ratelimiterservice.service;

import com.tsf.dpi.common.dto.RateLimitResponse;
import com.tsf.dpi.ratelimiterservice.algorithm.SlidingWindowRateLimiter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class RateLimiterService {

    private final SlidingWindowRateLimiter slidingWindowRateLimiter;

    /**
     * Check rate limit for a given IP and endpoint combination.
     * Key format: "ip:endpoint" — allows different limits per endpoint if needed.
     * If endpoint is null, key is just the IP.
     */
    public RateLimitResponse checkLimit(String ip, String endpoint) {
        String key = endpoint != null ? ip + ":" + endpoint : ip;

        boolean allowed = slidingWindowRateLimiter.isAllowed(key);

        return RateLimitResponse.builder()
                .allowed(allowed)
                .remainingRequests(slidingWindowRateLimiter.getRemainingRequests(key))
                .resetTimeInSeconds(slidingWindowRateLimiter.getResetTimeSeconds(key))
                .build();
    }
}