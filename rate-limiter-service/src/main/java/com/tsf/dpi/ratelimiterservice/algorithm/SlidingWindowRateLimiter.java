package com.tsf.dpi.ratelimiterservice.algorithm;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

/**
 * Sliding window rate limiter using Redis sorted sets.
 *
 * Each key stores a sorted set where:
 *   - member  = unique request timestamp (nanos as string)
 *   - score   = epoch milliseconds of the request
 *
 * Algorithm per request:
 *   1. ZREMRANGEBYSCORE — remove all members older than (now - windowMs)
 *   2. ZCARD            — count remaining members = requests in window
 *   3. if count < maxRequests → ZADD new member + EXPIRE key
 *      else → request is denied
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SlidingWindowRateLimiter {

    private final RedisTemplate<String, String> redisTemplate;

    @Value("${rate-limiter.window-size-seconds:60}")
    private long windowSizeSeconds;

    @Value("${rate-limiter.max-requests:100}")
    private long maxRequests;

    /**
     * @param key         unique key — typically "ip:endpoint" or just "ip"
     * @return            true if request is allowed, false if limit exceeded
     */
    public boolean isAllowed(String key) {
        long nowMs      = Instant.now().toEpochMilli();
        long windowMs   = windowSizeSeconds * 1000;
        long windowStart = nowMs - windowMs;

        String redisKey = "rate_limit:" + key;

        // 1. Remove timestamps outside the current window
        redisTemplate.opsForZSet()
                .removeRangeByScore(redisKey, 0, windowStart);

        // 2. Count requests inside the window
        Long currentCount = redisTemplate.opsForZSet().zCard(redisKey);
        long count = currentCount != null ? currentCount : 0L;

        log.debug("Rate limit check — key: {}, count: {}/{}", key, count, maxRequests);

        if (count < maxRequests) {
            // 3. Record this request — use nanos as unique member to avoid collisions
            String member = String.valueOf(System.nanoTime());
            redisTemplate.opsForZSet().add(redisKey, member, nowMs);

            // Reset TTL on every request so the key expires if the IP goes quiet
            redisTemplate.expire(redisKey, windowSizeSeconds * 2, TimeUnit.SECONDS);
            return true;
        }

        log.warn("Rate limit exceeded — key: {}, count: {}/{}", key, count, maxRequests);
        return false;
    }

    /**
     * Returns how many requests remain in the current window.
     */
    public long getRemainingRequests(String key) {
        String redisKey  = "rate_limit:" + key;
        long   nowMs     = Instant.now().toEpochMilli();
        long   windowMs  = windowSizeSeconds * 1000;

        redisTemplate.opsForZSet()
                .removeRangeByScore(redisKey, 0, nowMs - windowMs);

        Long count = redisTemplate.opsForZSet().zCard(redisKey);
        long used  = count != null ? count : 0L;
        return Math.max(0L, maxRequests - used);
    }

    /**
     * Returns seconds until the oldest request in the window expires.
     * Used to populate the resetTimeInSeconds field of RateLimitResponse.
     */
    public long getResetTimeSeconds(String key) {
        String redisKey = "rate_limit:" + key;

        // Score of the oldest member = its timestamp in ms
        var oldest = redisTemplate.opsForZSet()
                .rangeWithScores(redisKey, 0, 0);

        if (oldest == null || oldest.isEmpty()) {
            return windowSizeSeconds;
        }

        Double oldestScore = oldest.iterator().next().getScore();
        if (oldestScore == null) return windowSizeSeconds;

        long oldestMs  = oldestScore.longValue();
        long expiresAt = oldestMs + (windowSizeSeconds * 1000);
        long remaining = (expiresAt - Instant.now().toEpochMilli()) / 1000;
        return Math.max(0L, remaining);
    }

    // Visible for testing
    long getWindowSizeSeconds() { return windowSizeSeconds; }
    long getMaxRequests()       { return maxRequests; }
}