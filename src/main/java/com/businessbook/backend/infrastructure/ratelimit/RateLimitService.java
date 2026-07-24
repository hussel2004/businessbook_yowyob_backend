package com.businessbook.backend.infrastructure.ratelimit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Range;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * Rate limiting service using Redis sliding window algorithm.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RateLimitService {

    private final ReactiveRedisTemplate<String, Object> redisTemplate;

    private static final String RATE_LIMIT_PREFIX = "rate_limit:";

    /**
     * Check if the request is allowed based on rate limit.
     *
     * @param key         Unique identifier (e.g., IP address, user ID)
     * @param maxRequests Maximum requests allowed in the window
     * @param windowSize  Time window duration
     * @return Mono<Boolean> true if request is allowed, false if rate limited
     */
    public Mono<RateLimitResult> checkRateLimit(String key, int maxRequests, Duration windowSize) {
        String redisKey = RATE_LIMIT_PREFIX + key;
        long now = System.currentTimeMillis();
        long windowStart = now - windowSize.toMillis();

        return redisTemplate.opsForZSet()
                // Remove old entries outside the window
                .removeRangeByScore(redisKey, Range.closed(0.0, (double) windowStart))
                .then(
                        // Count current requests in window
                        redisTemplate.opsForZSet().count(redisKey, Range.closed((double) windowStart, (double) now)))
                .flatMap(count -> {
                    if (count < maxRequests) {
                        // Add new request timestamp
                        return redisTemplate.opsForZSet()
                                .add(redisKey, String.valueOf(now), now)
                                .then(redisTemplate.expire(redisKey, windowSize))
                                .thenReturn(RateLimitResult.allowed(maxRequests - count.intValue() - 1, maxRequests));
                    } else {
                        log.warn("Rate limit exceeded for key: {}", key);
                        return Mono.just(RateLimitResult.limited(0, maxRequests));
                    }
                })
                .onErrorResume(e -> {
                    log.error("Rate limit check failed for key {}: {}", key, e.getMessage());
                    // Allow request on Redis failure (fail-open)
                    return Mono.just(RateLimitResult.allowed(maxRequests, maxRequests));
                });
    }

    /**
     * Check API rate limit (default: 100 requests per minute).
     */
    public Mono<RateLimitResult> checkApiRateLimit(String clientId) {
        return checkRateLimit("api:" + clientId, 100, Duration.ofMinutes(1));
    }

    /**
     * Check login rate limit (stricter: 5 attempts per minute).
     */
    public Mono<RateLimitResult> checkLoginRateLimit(String identifier) {
        return checkRateLimit("login:" + identifier, 5, Duration.ofMinutes(1));
    }

    /**
     * Check search rate limit (moderate: 30 requests per minute).
     */
    public Mono<RateLimitResult> checkSearchRateLimit(String clientId) {
        return checkRateLimit("search:" + clientId, 30, Duration.ofMinutes(1));
    }

    /**
     * Result of rate limit check.
     */
    public record RateLimitResult(
            boolean allowed,
            int remaining,
            int limit) {
        public static RateLimitResult allowed(int remaining, int limit) {
            return new RateLimitResult(true, remaining, limit);
        }

        public static RateLimitResult limited(int remaining, int limit) {
            return new RateLimitResult(false, remaining, limit);
        }
    }
}
