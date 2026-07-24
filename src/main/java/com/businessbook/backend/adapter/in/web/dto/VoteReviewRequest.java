package com.businessbook.backend.adapter.in.web.dto;

/**
 * Request DTO for voting on a review.
 */
public record VoteReviewRequest(
        String voteType // helpful, not_helpful
) {
}
