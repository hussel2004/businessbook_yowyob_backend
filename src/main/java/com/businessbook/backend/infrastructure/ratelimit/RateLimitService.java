package com.businessbook.backend.infrastructure.ratelimit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Range;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limite le nombre de requêtes par client.
 *
 * <p>Redis partage le décompte entre plusieurs instances. S'il ne répond pas, le décompte continue en
 * mémoire : la protection reste active et les requêtes ne sont pas ralenties par des essais de connexion.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RateLimitService {

    private static final String RATE_LIMIT_PREFIX = "rate_limit:";
    private static final long PAUSE_SANS_REDIS_MS = 30_000;
    private static final int CLIENTS_EN_MEMOIRE = 10_000;

    private final ReactiveRedisTemplate<String, Object> redisTemplate;

    @Value("${app.rate-limit.api:600}")
    private int apiLimit;
    @Value("${app.rate-limit.search:120}")
    private int searchLimit;
    @Value("${app.rate-limit.login:30}")
    private int loginLimit;

    private final Map<String, Fenetre> memoire = new ConcurrentHashMap<>();
    private volatile long redisReessayeA;
    private volatile boolean redisPerdu;

    /**
     * @param key         identifiant du client (adresse IP)
     * @param maxRequests nombre de requêtes permises pendant la fenêtre
     * @param windowSize  durée de la fenêtre
     */
    public Mono<RateLimitResult> checkRateLimit(String key, int maxRequests, Duration windowSize) {
        if (System.currentTimeMillis() < redisReessayeA) {
            return Mono.fromSupplier(() -> enMemoire(key, maxRequests, windowSize));
        }
        String redisKey = RATE_LIMIT_PREFIX + key;
        long now = System.currentTimeMillis();
        long windowStart = now - windowSize.toMillis();

        return redisTemplate.opsForZSet()
                .removeRangeByScore(redisKey, Range.closed(0.0, (double) windowStart))
                .then(redisTemplate.opsForZSet().count(redisKey, Range.closed((double) windowStart, (double) now)))
                .flatMap(count -> {
                    if (count >= maxRequests) {
                        return Mono.just(RateLimitResult.limited(maxRequests));
                    }
                    // Valeur unique : deux requêtes de la même milliseconde comptent pour deux
                    return redisTemplate.opsForZSet()
                            .add(redisKey, now + ":" + UUID.randomUUID(), now)
                            .then(redisTemplate.expire(redisKey, windowSize))
                            .thenReturn(RateLimitResult.allowed(maxRequests - count.intValue() - 1, maxRequests));
                })
                .doOnNext(resultat -> redisRevenu())
                .onErrorResume(e -> {
                    redisAbsent(e);
                    return Mono.fromSupplier(() -> enMemoire(key, maxRequests, windowSize));
                });
    }

    /** Requêtes ordinaires. */
    public Mono<RateLimitResult> checkApiRateLimit(String clientId) {
        return checkRateLimit("api:" + clientId, apiLimit, Duration.ofMinutes(1));
    }

    /** Connexion, inscription, mot de passe : plus strict, contre les essais de mots de passe en série. */
    public Mono<RateLimitResult> checkLoginRateLimit(String identifier) {
        return checkRateLimit("login:" + identifier, loginLimit, Duration.ofMinutes(1));
    }

    /** Recherches. */
    public Mono<RateLimitResult> checkSearchRateLimit(String clientId) {
        return checkRateLimit("search:" + clientId, searchLimit, Duration.ofMinutes(1));
    }

    private RateLimitResult enMemoire(String key, int maxRequests, Duration windowSize) {
        long now = System.currentTimeMillis();
        if (memoire.size() > CLIENTS_EN_MEMOIRE) {
            memoire.values().removeIf(f -> now >= f.fin());
        }
        Fenetre fenetre = memoire.compute(key, (k, f) -> f == null || now >= f.fin()
                ? new Fenetre(now + windowSize.toMillis(), 1)
                : new Fenetre(f.fin(), f.nombre() + 1));
        return fenetre.nombre() > maxRequests
                ? RateLimitResult.limited(maxRequests)
                : RateLimitResult.allowed(maxRequests - fenetre.nombre(), maxRequests);
    }

    private void redisAbsent(Throwable e) {
        redisReessayeA = System.currentTimeMillis() + PAUSE_SANS_REDIS_MS;
        if (!redisPerdu) {
            redisPerdu = true;
            log.warn("Redis ne répond pas ({}) : la limitation de débit continue en mémoire", e.getMessage());
        }
    }

    private void redisRevenu() {
        if (redisPerdu) {
            redisPerdu = false;
            memoire.clear();
            log.info("Redis répond de nouveau : la limitation de débit repasse par lui");
        }
    }

    private record Fenetre(long fin, int nombre) {
    }

    public record RateLimitResult(boolean allowed, int remaining, int limit) {
        public static RateLimitResult allowed(int remaining, int limit) {
            return new RateLimitResult(true, remaining, limit);
        }

        public static RateLimitResult limited(int limit) {
            return new RateLimitResult(false, 0, limit);
        }
    }
}
