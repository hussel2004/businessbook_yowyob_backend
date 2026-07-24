package com.businessbook.backend.adapter.in.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for rating summary.
 */
public record RatingSummaryResponse(
        UUID ratableId,
        String ratableType,
        Integer totalRatings,
        BigDecimal averageRating,
        Integer rating1Count,
        Integer rating2Count,
        Integer rating3Count,
        Integer rating4Count,
        Integer rating5Count,
        Instant updatedAt) {
}
