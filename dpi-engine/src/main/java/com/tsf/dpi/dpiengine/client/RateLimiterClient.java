package com.tsf.dpi.dpiengine.client;

import com.tsf.dpi.common.dto.RateLimitResponse;
import com.tsf.dpi.dpiengine.client.dto.RateLimitRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "rate-limiter-service", fallback = RateLimiterClientFallback.class)
public interface RateLimiterClient {

    @PostMapping("/api/rate-limiter/check")
    RateLimitResponse checkLimit(@RequestBody RateLimitRequest request);
}