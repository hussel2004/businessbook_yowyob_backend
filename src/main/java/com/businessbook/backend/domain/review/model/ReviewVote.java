package com.businessbook.backend.domain.review.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing a vote (helpful/not helpful) on a review.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewVote {

    private UUID id;
    private UUID reviewId;
    private UUID actorId;
    private String voteType; // helpful, not_helpful
    private String reportReason; // Used if voting with report
    private Instant createdAt;

    /**
     * Vote type constants.
     */
    public static final String VOTE_HELPFUL = "helpful";
    public static final String VOTE_NOT_HELPFUL = "not_helpful";

    /**
     * Check if this is a helpful vote.
     */
    public boolean isHelpful() {
        return VOTE_HELPFUL.equals(voteType);
    }
}
