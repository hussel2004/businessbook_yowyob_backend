package com.businessbook.backend.infrastructure.scheduler;

import com.businessbook.backend.domain.analytics.port.in.AnalyticsUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Scheduled job for daily analytics aggregation.
 */
@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class AnalyticsAggregationJob {

    private final AnalyticsUseCase analyticsUseCase;

    /**
     * Run daily aggregation at 00:05 every day.
     * Aggregates the previous day's events into analytics_daily.
     */
    @Scheduled(cron = "0 5 0 * * *")
    public void aggregateDailyAnalytics() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        log.info("Starting daily analytics aggregation for date: {}", yesterday);

        try {
            analyticsUseCase.runDailyAggregation(yesterday)
                    .doOnSuccess(v -> log.info("Daily analytics aggregation completed for date: {}", yesterday))
                    .doOnError(e -> log.error("Daily analytics aggregation failed for date: {}", yesterday, e))
                    .subscribe();
        } catch (Exception e) {
            log.error("Failed to start daily analytics aggregation", e);
        }
    }
}
