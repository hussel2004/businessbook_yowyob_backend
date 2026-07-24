package com.businessbook.backend.domain.analytics.port.out;

import com.businessbook.backend.domain.analytics.model.AnalyticsDaily;
import com.businessbook.backend.domain.analytics.model.AnalyticsEvent;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Port for analytics persistence operations.
 */
public interface AnalyticsRepository {

    Mono<AnalyticsEvent> save(AnalyticsEvent event);

    Flux<AnalyticsEvent> findByTargetTypeAndTargetId(String targetType, UUID targetId);

    Flux<AnalyticsEvent> findByTargetTypeAndTargetIdAndCreatedAtBetween(
            String targetType, UUID targetId, Instant start, Instant end);

    Mono<Long> countByTargetTypeAndTargetIdAndEventType(
            String targetType, UUID targetId, String eventType);

    Mono<Long> countByTargetTypeAndTargetIdAndEventTypeAndCreatedAtBetween(
            String targetType, UUID targetId, String eventType, Instant start, Instant end);

    // Daily aggregates
    Mono<AnalyticsDaily> findDailyByTargetTypeAndTargetIdAndDate(
            String targetType, UUID targetId, LocalDate date);

    Flux<AnalyticsDaily> findDailyByTargetTypeAndTargetIdBetweenDates(
            String targetType, UUID targetId, LocalDate startDate, LocalDate endDate);

    Mono<AnalyticsDaily> saveDaily(AnalyticsDaily daily);

    Mono<AnalyticsDaily> upsertDaily(AnalyticsDaily daily);
}
