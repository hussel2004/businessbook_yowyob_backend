package com.businessbook.backend.infrastructure.cache;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.function.Supplier;

/**
 * Reactive cache service for Redis caching operations.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ReactiveCacheService {

    private final ReactiveRedisTemplate<String, Object> redisTemplate;

    private static final Duration DEFAULT_TTL = Duration.ofMinutes(15);

    /**
     * Get a value from cache or compute it if not present.
     */
    public <T> Mono<T> getOrCompute(String key, Supplier<Mono<T>> supplier, Class<T> type) {
        return getOrCompute(key, supplier, type, DEFAULT_TTL);
    }

    /**
     * Get a value from cache or compute it if not present with custom TTL.
     */
    @SuppressWarnings("unchecked")
    public <T> Mono<T> getOrCompute(String key, Supplier<Mono<T>> supplier, Class<T> type, Duration ttl) {
        return redisTemplate.opsForValue().get(key)
                .map(value -> (T) value)
                .switchIfEmpty(
                        supplier.get()
                                .flatMap(value -> put(key, value, ttl).thenReturn(value)))
                .doOnError(e -> log.warn("Cache operation failed for key {}: {}", key, e.getMessage()));
    }

    /**
     * Put a value in cache with default TTL.
     */
    public <T> Mono<Boolean> put(String key, T value) {
        return put(key, value, DEFAULT_TTL);
    }

    /**
     * Put a value in cache with custom TTL.
     */
    public <T> Mono<Boolean> put(String key, T value, Duration ttl) {
        return redisTemplate.opsForValue().set(key, value, ttl)
                .doOnSuccess(result -> log.debug("Cached key {} with TTL {}", key, ttl))
                .doOnError(e -> log.warn("Failed to cache key {}: {}", key, e.getMessage()));
    }

    /**
     * Get a value from cache.
     */
    @SuppressWarnings("unchecked")
    public <T> Mono<T> get(String key, Class<T> type) {
        return redisTemplate.opsForValue().get(key)
                .map(value -> (T) value);
    }

    /**
     * Delete a value from cache.
     */
    public Mono<Boolean> delete(String key) {
        return redisTemplate.delete(key)
                .map(count -> count > 0)
                .doOnSuccess(deleted -> log.debug("Deleted cache key {}: {}", key, deleted));
    }

    /**
     * Delete all keys matching a pattern.
     */
    public Mono<Long> deleteByPattern(String pattern) {
        return redisTemplate.keys(pattern)
                .collectList()
                .flatMap(keys -> {
                    if (keys.isEmpty()) {
                        return Mono.just(0L);
                    }
                    return redisTemplate.delete(keys.toArray(new String[0]));
                })
                .doOnSuccess(count -> log.debug("Deleted {} keys matching pattern {}", count, pattern));
    }

    /**
     * Evict cache for an organization (all related caches).
     */
    public Mono<Void> evictOrganizationCache(String organizationId) {
        return deleteByPattern(CacheNames.ORGANIZATIONS + ":*" + organizationId + "*")
                .then(deleteByPattern(CacheNames.ORGANIZATION_STATS + ":" + organizationId))
                .then(deleteByPattern(CacheNames.RATING_SUMMARY + ":" + organizationId))
                .then();
    }

    /**
     * Build a cache key from parts.
     */
    public static String buildKey(String cacheName, Object... parts) {
        StringBuilder sb = new StringBuilder(cacheName);
        for (Object part : parts) {
            sb.append(":").append(part);
        }
        return sb.toString();
    }
}
