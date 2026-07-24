package com.businessbook.backend.adapter.in.web.dto;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Request DTO for creating a review.
 */
public record CreateReviewRequest(
        String reviewableType, // organization, branch, service
        UUID reviewableId,
        Short rating, // 1-5
        String title,
        String content,
        Boolean isVerifiedPurchase,
        LocalDate visitDate) {
}
