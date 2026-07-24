package com.businessbook.backend.adapter.in.web.dto;

/**
 * Request DTO for reporting a review.
 */
public record ReportReviewRequest(
        String reason, // spam, offensive, fake, other
        String description) {
}
