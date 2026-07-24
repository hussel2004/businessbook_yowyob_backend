package com.businessbook.backend.domain.review.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing aggregated review statistics for an entity.
 * Denormalized for performance.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewStats {

    private UUID id;
    private String reviewableType; // organization, branch, service
    private UUID reviewableId;
    private Integer totalReviews;
    private BigDecimal averageRating; // 1.0 - 5.0
    private Integer rating1Count;
    private Integer rating2Count;
    private Integer rating3Count;
    private Integer rating4Count;
    private Integer rating5Count;
    private Instant lastReviewAt;
    private Instant updatedAt;

    /**
     * Get the rating distribution as an array [1-star, 2-star, 3-star, 4-star,
     * 5-star].
     */
    public int[] getRatingDistribution() {
        return new int[] {
                rating1Count != null ? rating1Count : 0,
                rating2Count != null ? rating2Count : 0,
                rating3Count != null ? rating3Count : 0,
                rating4Count != null ? rating4Count : 0,
                rating5Count != null ? rating5Count : 0
        };
    }

    /**
     * Recalculate average rating from individual counts.
     */
    public void recalculateAverage() {
        int total = (rating1Count != null ? rating1Count : 0)
                + (rating2Count != null ? rating2Count : 0)
                + (rating3Count != null ? rating3Count : 0)
                + (rating4Count != null ? rating4Count : 0)
                + (rating5Count != null ? rating5Count : 0);

        if (total == 0) {
            this.averageRating = null;
            this.totalReviews = 0;
            return;
        }

        int sum = (rating1Count != null ? rating1Count * 1 : 0)
                + (rating2Count != null ? rating2Count * 2 : 0)
                + (rating3Count != null ? rating3Count * 3 : 0)
                + (rating4Count != null ? rating4Count * 4 : 0)
                + (rating5Count != null ? rating5Count * 5 : 0);

        this.averageRating = BigDecimal.valueOf(sum).divide(BigDecimal.valueOf(total), 1,
                java.math.RoundingMode.HALF_UP);
        this.totalReviews = total;
    }
}
