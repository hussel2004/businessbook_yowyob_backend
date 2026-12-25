package com.businessbook.backend.infrastructure.ratelimit;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.core.ReactiveZSetOperations;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RateLimitServiceTest {

    private final AtomicInteger appelsRedis = new AtomicInteger();

    @SuppressWarnings("unchecked")
    private RateLimitService sansRedis() {
        ReactiveZSetOperations<String, Object> ops = mock(ReactiveZSetOperations.class, appel -> Mono.error(() -> {
            appelsRedis.incrementAndGet();
            return new IllegalStateException("Redis absent");
        }));
        ReactiveRedisTemplate<String, Object> redis = mock(ReactiveRedisTemplate.class);
        when(redis.opsForZSet()).thenReturn(ops);
        return new RateLimitService(redis);
    }

    @Test
    void sansRedisLaLimiteResteAppliqueeParClient() {
        RateLimitService service = sansRedis();
        Duration minute = Duration.ofMinutes(1);
        assertThat(service.checkRateLimit("a", 2, minute).block().allowed()).isTrue();
        assertThat(service.checkRateLimit("a", 2, minute).block().allowed()).isTrue();
        assertThat(service.checkRateLimit("a", 2, minute).block().allowed()).isFalse();
        assertThat(service.checkRateLimit("b", 2, minute).block().allowed()).isTrue();
        assertThat(appelsRedis).as("Redis n'est pas réessayé à chaque requête").hasValue(1);
    }

    @Test
    void laFenetreSeRouvre() throws InterruptedException {
        RateLimitService service = sansRedis();
        Duration courte = Duration.ofMillis(800);
        assertThat(service.checkRateLimit("a", 1, courte).block().allowed()).isTrue();
        assertThat(service.checkRateLimit("a", 1, courte).block().allowed()).isFalse();
        Thread.sleep(900);
        assertThat(service.checkRateLimit("a", 1, courte).block().allowed()).isTrue();
    }
}
