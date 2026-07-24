package com.businessbook.backend.domain.review.port.in;

import com.businessbook.backend.domain.review.model.QuickRating;
import com.businessbook.backend.domain.review.model.RatingSummary;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Use case interface for quick rating operations.
 */
public interface QuickRatingUseCase {

    /**
     * Submit a quick rating (1-5 stars only).
     */
    Mono<QuickRating> submitQuickRating(UUID actorId, QuickRateCommand command);

    /**
     * Update an existing quick rating.
     */
    Mono<QuickRating> updateQuickRating(UUID actorId, QuickRateCommand command);

    /**
     * Remove a quick rating.
     */
    Mono<Void> removeQuickRating(UUID actorId, String ratableType, UUID ratableId);

    /**
     * Get the user's quick rating for an entity.
     */
    Mono<QuickRating> getUserQuickRating(UUID actorId, String ratableType, UUID ratableId);

    /**
     * Get rating summary (aggregated stats) for an organization.
     */
    Mono<RatingSummary> getOrganizationRatingSummary(UUID organizationId);

    /**
     * Get rating summary for any entity.
     */
    Mono<RatingSummary> getRatingSummary(String ratableType, UUID ratableId);

    /**
     * Get all quick ratings by a user.
     */
    Flux<QuickRating> getUserQuickRatings(UUID actorId);

    /**
     * Check if user has rated an organization.
     */
    Mono<Boolean> hasUserRatedOrganization(UUID userId, UUID organizationId);

    // --- Commands ---

    record QuickRateCommand(
            String ratableType, // organization, branch, service
            UUID ratableId,
            Short rating // 1-5
    ) {
    }
}
