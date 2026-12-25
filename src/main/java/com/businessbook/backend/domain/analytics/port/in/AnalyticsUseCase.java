package com.businessbook.backend.domain.analytics.port.in;

import com.businessbook.backend.domain.analytics.model.AnalyticsDaily;
import com.businessbook.backend.domain.analytics.model.AnalyticsEvent;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.util.Collection;
import java.util.UUID;

/**
 * Use case interface for analytics operations.
 */
public interface AnalyticsUseCase {

    /**
     * Track a view event.
     */
    Mono<AnalyticsEvent> trackView(TrackEventCommand command);

    /**
     * Track a click event.
     */
    Mono<AnalyticsEvent> trackClick(TrackEventCommand command);

    /**
     * Get analytics dashboard for an organization.
     */
    Mono<AnalyticsSummary> getOrganizationAnalytics(UUID organizationId, LocalDate startDate, LocalDate endDate);

    /**
     * Get daily analytics for a target.
     */
    Flux<AnalyticsDaily> getDailyAnalytics(String targetType, UUID targetId, LocalDate startDate, LocalDate endDate);

    /** Compte une apparition dans les résultats de recherche pour chaque entreprise affichée. */
    Mono<Void> countSearchAppearances(Collection<UUID> organizationIds);

    record TrackEventCommand(
            String targetType,
            UUID targetId,
            String eventType,
            UUID actorId,
            String sessionId,
            String ipAddress,
            String userAgent,
            String referrer,
            String utmSource,
            String utmMedium,
            String utmCampaign,
            String deviceType,
            String metadata) {
    }

    record AnalyticsSummary(
            UUID targetId,
            String targetType,
            LocalDate startDate,
            LocalDate endDate,
            Long totalViews,
            Long uniqueViews,
            Long totalClicks,
            Long clicksPhone,
            Long clicksWebsite,
            Long clicksWhatsapp,
            Long clicksEmail,
            Long clicksDirections,
            Long searchAppearances,
            Long favorites,
            Long shares) {
    }
}
