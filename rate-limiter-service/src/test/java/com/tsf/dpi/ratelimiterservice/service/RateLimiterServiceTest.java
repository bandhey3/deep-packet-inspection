package com.tsf.dpi.ratelimiterservice.service;

import com.tsf.dpi.common.dto.RateLimitResponse;
import com.tsf.dpi.ratelimiterservice.algorithm.SlidingWindowRateLimiter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RateLimiterServiceTest {

    @Mock
    SlidingWindowRateLimiter slidingWindowRateLimiter;
    @InjectMocks RateLimiterService rateLimiterService;

    @Test
    void checkLimit_buildsCompoundKey_whenEndpointProvided() {
        when(slidingWindowRateLimiter.isAllowed("1.2.3.4:/api/inspect")).thenReturn(true);
        when(slidingWindowRateLimiter.getRemainingRequests("1.2.3.4:/api/inspect")).thenReturn(99L);
        when(slidingWindowRateLimiter.getResetTimeSeconds("1.2.3.4:/api/inspect")).thenReturn(45L);

        RateLimitResponse response = rateLimiterService.checkLimit("1.2.3.4", "/api/inspect");

        assertThat(response.isAllowed()).isTrue();
        assertThat(response.getRemainingRequests()).isEqualTo(99L);
        assertThat(response.getResetTimeInSeconds()).isEqualTo(45L);
        verify(slidingWindowRateLimiter).isAllowed("1.2.3.4:/api/inspect");
    }

    @Test
    void checkLimit_usesIpOnly_whenEndpointIsNull() {
        when(slidingWindowRateLimiter.isAllowed("1.2.3.4")).thenReturn(false);
        when(slidingWindowRateLimiter.getRemainingRequests("1.2.3.4")).thenReturn(0L);
        when(slidingWindowRateLimiter.getResetTimeSeconds("1.2.3.4")).thenReturn(30L);

        RateLimitResponse response = rateLimiterService.checkLimit("1.2.3.4", null);

        assertThat(response.isAllowed()).isFalse();
        assertThat(response.getRemainingRequests()).isEqualTo(0L);
        verify(slidingWindowRateLimiter).isAllowed("1.2.3.4");
    }

    @Test
    void checkLimit_returnsAllowedFalse_whenLimitExceeded() {
        when(slidingWindowRateLimiter.isAllowed(any())).thenReturn(false);
        when(slidingWindowRateLimiter.getRemainingRequests(any())).thenReturn(0L);
        when(slidingWindowRateLimiter.getResetTimeSeconds(any())).thenReturn(55L);

        RateLimitResponse response = rateLimiterService.checkLimit("9.9.9.9", null);

        assertThat(response.isAllowed()).isFalse();
        assertThat(response.getRemainingRequests()).isZero();
    }
}