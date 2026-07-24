package com.businessbook.backend.adapter.out.persistence.analytics;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.util.UUID;

@Repository
public interface AnalyticsDailyR2dbcRepository extends ReactiveCrudRepository<AnalyticsDailyEntity, UUID> {

    Mono<AnalyticsDailyEntity> findByTargetTypeAndTargetIdAndDate(
            String targetType, UUID targetId, LocalDate date);

    @Query("SELECT * FROM analytics_daily WHERE target_type = :targetType AND target_id = :targetId AND date BETWEEN :startDate AND :endDate ORDER BY date")
    Flux<AnalyticsDailyEntity> findByTargetTypeAndTargetIdAndDateBetween(
            String targetType, UUID targetId, LocalDate startDate, LocalDate endDate);
}
