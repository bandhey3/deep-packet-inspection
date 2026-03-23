package com.tsf.dpi.ratelimiterservice.controller;

import com.tsf.dpi.common.dto.RateLimitResponse;
import com.tsf.dpi.ratelimiterservice.dto.RateLimitRequest;
import com.tsf.dpi.ratelimiterservice.service.RateLimiterService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/rate-limiter")
@RequiredArgsConstructor
public class RateLimitController {

    private final RateLimiterService rateLimiterService;

    /**
     * POST /api/rate-limiter/check
     * Called by dpi-engine via Feign on every inspection request.
     * Returns 200 with allowed=false rather than 429 so dpi-engine
     * decides how to handle the limit breach (block, alert, log).
     */
    @PostMapping("/check")
    public ResponseEntity<RateLimitResponse> checkLimit(
            @Valid @RequestBody RateLimitRequest request) {
        log.debug("Rate limit check — ip: {}, endpoint: {}",
                request.getIp(), request.getEndpoint());
        return ResponseEntity.ok(
                rateLimiterService.checkLimit(request.getIp(), request.getEndpoint()));
    }

    /**
     * GET /api/rate-limiter/status/{ip}
     * Admin endpoint — check current rate limit status for an IP
     * without consuming a request slot.
     */
    @GetMapping("/status/{ip}")
    public ResponseEntity<RateLimitResponse> getStatus(@PathVariable String ip) {
        return ResponseEntity.ok(rateLimiterService.checkLimit(ip, null));
    }
}