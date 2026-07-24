package com.businessbook.backend.adapter.out.persistence.analytics;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

@Repository
public interface AnalyticsEventR2dbcRepository extends ReactiveCrudRepository<AnalyticsEventEntity, UUID> {

    Flux<AnalyticsEventEntity> findByTargetTypeAndTargetId(String targetType, UUID targetId);

    Flux<AnalyticsEventEntity> findByTargetTypeAndTargetIdAndCreatedAtBetween(
            String targetType, UUID targetId, Instant start, Instant end);

    Mono<Long> countByTargetTypeAndTargetIdAndEventType(
            String targetType, UUID targetId, String eventType);

    @Query("SELECT COUNT(*) FROM analytics WHERE target_type = :targetType AND target_id = :targetId AND event_type = :eventType AND created_at BETWEEN :start AND :end")
    Mono<Long> countByTargetTypeAndTargetIdAndEventTypeAndCreatedAtBetween(
            String targetType, UUID targetId, String eventType, Instant start, Instant end);

    @Query("SELECT DISTINCT target_type, target_id FROM analytics WHERE created_at BETWEEN :start AND :end")
    Flux<AnalyticsEventEntity> findDistinctTargetsBetween(Instant start, Instant end);
}
