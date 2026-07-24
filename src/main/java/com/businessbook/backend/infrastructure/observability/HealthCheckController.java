package com.businessbook.backend.infrastructure.observability;

import io.r2dbc.spi.ConnectionFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Health check endpoints for monitoring and orchestration.
 */
@RestController
@RequestMapping("/health")
@RequiredArgsConstructor
@Slf4j
public class HealthCheckController {

    private final ConnectionFactory connectionFactory;
    private final ReactiveRedisTemplate<String, Object> redisTemplate;

    private static final Duration HEALTH_CHECK_TIMEOUT = Duration.ofSeconds(5);

    /**
     * Basic health check - returns UP if the application is running.
     */
    @GetMapping
    public Mono<ResponseEntity<Map<String, Object>>> healthCheck() {
        return Mono.just(ResponseEntity.ok(Map.of(
                "status", "UP",
                "timestamp", Instant.now().toString())));
    }

    /**
     * Detailed health check including all dependencies.
     */
    @GetMapping("/detailed")
    public Mono<ResponseEntity<Map<String, Object>>> detailedHealthCheck() {
        Map<String, Object> health = new LinkedHashMap<>();
        health.put("status", "UP");
        health.put("timestamp", Instant.now().toString());

        return checkDatabase()
                .flatMap(dbStatus -> {
                    health.put("database", dbStatus);
                    return checkRedis();
                })
                .flatMap(redisStatus -> {
                    health.put("redis", redisStatus);

                    // Determine overall status
                    boolean dbUp = "UP".equals(((Map<?, ?>) health.get("database")).get("status"));
                    boolean redisUp = "UP".equals(((Map<?, ?>) health.get("redis")).get("status"));

                    if (!dbUp) {
                        health.put("status", "DOWN");
                    } else if (!redisUp) {
                        health.put("status", "DEGRADED");
                    }

                    return Mono.just(ResponseEntity.ok(health));
                })
                .timeout(HEALTH_CHECK_TIMEOUT)
                .onErrorResume(e -> {
                    log.error("Health check failed: {}", e.getMessage());
                    health.put("status", "DOWN");
                    health.put("error", e.getMessage());
                    return Mono.just(ResponseEntity.status(503).body(health));
                });
    }

    /**
     * Liveness probe - returns 200 if the application is alive.
     */
    @GetMapping("/live")
    public Mono<ResponseEntity<Map<String, String>>> livenessProbe() {
        return Mono.just(ResponseEntity.ok(Map.of("status", "UP")));
    }

    /**
     * Readiness probe - checks if the application is ready to serve traffic.
     */
    @GetMapping("/ready")
    public Mono<ResponseEntity<Map<String, String>>> readinessProbe() {
        return checkDatabase()
                .map(dbStatus -> {
                    if ("UP".equals(dbStatus.get("status"))) {
                        return ResponseEntity.ok(Map.of("status", "UP"));
                    } else {
                        return ResponseEntity.status(503).body(Map.of("status", "DOWN"));
                    }
                })
                .timeout(HEALTH_CHECK_TIMEOUT)
                .onErrorResume(e -> {
                    log.warn("Readiness check failed: {}", e.getMessage());
                    return Mono.just(ResponseEntity.status(503).body(Map.of("status", "DOWN")));
                });
    }

    private Mono<Map<String, Object>> checkDatabase() {
        long startTime = System.currentTimeMillis();

        return Mono.from(connectionFactory.create())
                .flatMap(connection -> Mono.from(connection.createStatement("SELECT 1").execute())
                        .doFinally(signal -> Mono.from(connection.close()).subscribe()))
                .thenReturn(Map.<String, Object>of(
                        "status", "UP",
                        "responseTime", (System.currentTimeMillis() - startTime) + "ms"))
                .onErrorResume(e -> Mono.just(Map.of(
                        "status", "DOWN",
                        "error", e.getMessage())));
    }

    private Mono<Map<String, Object>> checkRedis() {
        long startTime = System.currentTimeMillis();

        return redisTemplate.getConnectionFactory().getReactiveConnection()
                .ping()
                .map(pong -> Map.<String, Object>of(
                        "status", "UP",
                        "responseTime", (System.currentTimeMillis() - startTime) + "ms"))
                .onErrorResume(e -> Mono.just(Map.of(
                        "status", "DOWN",
                        "error", e.getMessage())));
    }
}
