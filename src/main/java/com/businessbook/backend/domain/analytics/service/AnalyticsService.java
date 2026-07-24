package com.businessbook.backend.domain.analytics.service;

import com.businessbook.backend.domain.analytics.model.AnalyticsDaily;
import com.businessbook.backend.domain.analytics.model.AnalyticsEvent;
import com.businessbook.backend.domain.analytics.port.in.AnalyticsUseCase;
import com.businessbook.backend.domain.analytics.port.out.AnalyticsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.LocalDate;

import java.util.UUID;

/**
 * Service implementation for analytics operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AnalyticsService implements AnalyticsUseCase {

    private final AnalyticsRepository analyticsRepository;

    @Override
    public Mono<AnalyticsEvent> trackView(TrackEventCommand command) {
        return trackEvent(command, AnalyticsEvent.EVENT_VIEW);
    }

    @Override
    public Mono<AnalyticsEvent> trackClick(TrackEventCommand command) {
        return trackEvent(command, command.eventType());
    }

    private Mono<AnalyticsEvent> trackEvent(TrackEventCommand command, String eventType) {
        log.debug("Tracking event: {} for {} {}", eventType, command.targetType(), command.targetId());

        AnalyticsEvent event = AnalyticsEvent.builder()
                .id(UUID.randomUUID())
                .targetType(command.targetType())
                .targetId(command.targetId())
                .eventType(eventType)
                .actorId(command.actorId())
                .sessionId(command.sessionId())
                .ipAddress(command.ipAddress())
                .userAgent(command.userAgent())
                .referrer(command.referrer())
                .utmSource(command.utmSource())
                .utmMedium(command.utmMedium())
                .utmCampaign(command.utmCampaign())
                .deviceType(command.deviceType())
                .metadata(command.metadata())
                .createdAt(Instant.now())
                .build();

        return analyticsRepository.save(event);
    }

    @Override
    public Mono<AnalyticsSummary> getOrganizationAnalytics(UUID organizationId, LocalDate startDate,
            LocalDate endDate) {
        log.debug("Getting analytics for organization {} from {} to {}", organizationId, startDate, endDate);

        return analyticsRepository.findDailyByTargetTypeAndTargetIdBetweenDates(
                AnalyticsEvent.TARGET_ORGANIZATION, organizationId, startDate, endDate)
                .reduce(
                        new long[] { 0, 0, 0, 0, 0, 0, 0, 0, 0, 0 }, // totals accumulator
                        (totals, daily) -> {
                            totals[0] += daily.getViews() != null ? daily.getViews() : 0;
                            totals[1] += daily.getUniqueViews() != null ? daily.getUniqueViews() : 0;
                            totals[2] += daily.getClicksPhone() != null ? daily.getClicksPhone() : 0;
                            totals[3] += daily.getClicksWebsite() != null ? daily.getClicksWebsite() : 0;
                            totals[4] += daily.getClicksWhatsapp() != null ? daily.getClicksWhatsapp() : 0;
                            totals[5] += daily.getClicksEmail() != null ? daily.getClicksEmail() : 0;
                            totals[6] += daily.getClicksDirections() != null ? daily.getClicksDirections() : 0;
                            totals[7] += daily.getSearchAppearances() != null ? daily.getSearchAppearances() : 0;
                            totals[8] += daily.getFavoritesAdded() != null ? daily.getFavoritesAdded() : 0;
                            totals[9] += daily.getShares() != null ? daily.getShares() : 0;
                            return totals;
                        })
                .map(totals -> new AnalyticsSummary(
                        organizationId,
                        AnalyticsEvent.TARGET_ORGANIZATION,
                        startDate,
                        endDate,
                        totals[0], // totalViews
                        totals[1], // uniqueViews
                        totals[2] + totals[3] + totals[4] + totals[5] + totals[6], // totalClicks
                        totals[2], // clicksPhone
                        totals[3], // clicksWebsite
                        totals[4], // clicksWhatsapp
                        totals[5], // clicksEmail
                        totals[6], // clicksDirections
                        totals[7], // searchAppearances
                        totals[8], // favorites
                        totals[9] // shares
                ));
    }

    @Override
    public Flux<AnalyticsDaily> getDailyAnalytics(String targetType, UUID targetId, LocalDate startDate,
            LocalDate endDate) {
        return analyticsRepository.findDailyByTargetTypeAndTargetIdBetweenDates(targetType, targetId, startDate,
                endDate);
    }

    @Override
    @Transactional
    public Mono<Void> runDailyAggregation(LocalDate date) {
        log.info("Running daily aggregation for date: {}", date);

        // Instant dayStart = date.atStartOfDay(ZoneOffset.UTC).toInstant();
        // Instant dayEnd = date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        // This is a simplified aggregation - in production you'd want to batch by
        // target
        // For now, we'll rely on the persistence adapter to handle upsert logic
        // The actual aggregation would query distinct targets and aggregate per target

        return Mono.empty(); // Placeholder - will be implemented with scheduled job
    }
}
