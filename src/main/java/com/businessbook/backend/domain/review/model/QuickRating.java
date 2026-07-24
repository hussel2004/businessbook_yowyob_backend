package com.businessbook.backend.domain.review.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing a quick rating (stars only, no review text).
 * Allows users to rate without writing a full review.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuickRating {

    private UUID id;
    private String ratableType; // organization, branch, service
    private UUID ratableId;
    private UUID actorId;
    private Short rating; // 1-5 stars
    private Instant createdAt;
    private Instant updatedAt;

    /**
     * Ratable type constants.
     */
    public static final String TYPE_ORGANIZATION = "organization";
    public static final String TYPE_BRANCH = "branch";
    public static final String TYPE_SERVICE = "service";

    /**
     * Validate the rating value (1-5).
     */
    public boolean isValidRating() {
        return rating != null && rating >= 1 && rating <= 5;
    }
}
