package com.businessbook.backend.domain.review.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing aggregated quick rating statistics.
 * Similar to ReviewStats but for quick ratings only.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RatingSummary {

    private UUID id;
    private String ratableType;
    private UUID ratableId;
    private Integer totalRatings;
    private BigDecimal averageRating;
    private Integer rating1Count;
    private Integer rating2Count;
    private Integer rating3Count;
    private Integer rating4Count;
    private Integer rating5Count;
    private Instant updatedAt;

    /**
     * Get the percentage distribution for display.
     */
    public double[] getPercentageDistribution() {
        int total = totalRatings != null ? totalRatings : 0;
        if (total == 0) {
            return new double[] { 0, 0, 0, 0, 0 };
        }
        return new double[] {
                (rating1Count != null ? rating1Count : 0) * 100.0 / total,
                (rating2Count != null ? rating2Count : 0) * 100.0 / total,
                (rating3Count != null ? rating3Count : 0) * 100.0 / total,
                (rating4Count != null ? rating4Count : 0) * 100.0 / total,
                (rating5Count != null ? rating5Count : 0) * 100.0 / total
        };
    }
}
