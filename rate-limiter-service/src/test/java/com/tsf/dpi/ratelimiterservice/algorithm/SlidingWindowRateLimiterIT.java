package com.tsf.dpi.ratelimiterservice.algorithm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
class SlidingWindowRateLimiterIT {

    @Container
    @SuppressWarnings("resource")
    static GenericContainer<?> redis =
            new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
                    .withExposedPorts(6379);

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
        // small window and low limit so tests run fast
        registry.add("rate-limiter.window-size-seconds", () -> "2");
        registry.add("rate-limiter.max-requests",        () -> "3");
    }

    @Autowired SlidingWindowRateLimiter rateLimiter;
    @Autowired RedisTemplate<String, String> redisTemplate;

    @BeforeEach
    void cleanRedis() {
        Set<String> keys = redisTemplate.keys("rate_limit:*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }

    @Test
    void isAllowed_allowsRequestsUnderLimit() {
        assertThat(rateLimiter.isAllowed("192.168.1.1")).isTrue();
        assertThat(rateLimiter.isAllowed("192.168.1.1")).isTrue();
        assertThat(rateLimiter.isAllowed("192.168.1.1")).isTrue();
    }

    @Test
    void isAllowed_blocksFourthRequest_whenLimitIsThree() {
        rateLimiter.isAllowed("10.0.0.1");
        rateLimiter.isAllowed("10.0.0.1");
        rateLimiter.isAllowed("10.0.0.1");

        // 4th request must be denied
        assertThat(rateLimiter.isAllowed("10.0.0.1")).isFalse();
    }

    @Test
    void isAllowed_allowsAgain_afterWindowExpires() throws InterruptedException {
        rateLimiter.isAllowed("10.0.0.2");
        rateLimiter.isAllowed("10.0.0.2");
        rateLimiter.isAllowed("10.0.0.2");
        assertThat(rateLimiter.isAllowed("10.0.0.2")).isFalse();

        // wait for 2-second window to expire
        Thread.sleep(2100);

        assertThat(rateLimiter.isAllowed("10.0.0.2")).isTrue();
    }

    @Test
    void isAllowed_tracksDifferentIpsIndependently() {
        // exhaust limit for IP A
        rateLimiter.isAllowed("1.1.1.1");
        rateLimiter.isAllowed("1.1.1.1");
        rateLimiter.isAllowed("1.1.1.1");
        assertThat(rateLimiter.isAllowed("1.1.1.1")).isFalse();

        // IP B should still be allowed
        assertThat(rateLimiter.isAllowed("2.2.2.2")).isTrue();
    }

    @Test
    void getRemainingRequests_decreasesWithEachRequest() {
        assertThat(rateLimiter.getRemainingRequests("3.3.3.3")).isEqualTo(3);
        rateLimiter.isAllowed("3.3.3.3");
        assertThat(rateLimiter.getRemainingRequests("3.3.3.3")).isEqualTo(2);
        rateLimiter.isAllowed("3.3.3.3");
        assertThat(rateLimiter.getRemainingRequests("3.3.3.3")).isEqualTo(1);
    }

    @Test
    void getResetTimeSeconds_isWithinWindow() {
        rateLimiter.isAllowed("4.4.4.4");

        long resetTime = rateLimiter.getResetTimeSeconds("4.4.4.4");

        // reset time must be between 0 and window size
        assertThat(resetTime).isGreaterThanOrEqualTo(0);
        assertThat(resetTime).isLessThanOrEqualTo(rateLimiter.getWindowSizeSeconds());
    }

    @Test
    void isAllowed_usesCompoundKey_forEndpointBasedLimiting() {
        // exhaust limit for ip:endpoint-A
        rateLimiter.isAllowed("5.5.5.5:/api/inspect");
        rateLimiter.isAllowed("5.5.5.5:/api/inspect");
        rateLimiter.isAllowed("5.5.5.5:/api/inspect");
        assertThat(rateLimiter.isAllowed("5.5.5.5:/api/inspect")).isFalse();

        // same IP, different endpoint — independent counter
        assertThat(rateLimiter.isAllowed("5.5.5.5:/api/other")).isTrue();
    }
}