package com.businessbook.backend.adapter.in.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for review statistics.
 */
public record ReviewStatsResponse(
        UUID reviewableId,
        String reviewableType,
        Integer totalReviews,
        BigDecimal averageRating,
        Integer rating1Count,
        Integer rating2Count,
        Integer rating3Count,
        Integer rating4Count,
        Integer rating5Count,
        Instant lastReviewAt) {
}
