package com.businessbook.backend.adapter.in.web.dto;

import java.time.LocalDate;

/**
 * Request DTO for updating a review.
 */
public record UpdateReviewRequest(
        Short rating, // 1-5
        String title,
        String content,
        LocalDate visitDate) {
}
