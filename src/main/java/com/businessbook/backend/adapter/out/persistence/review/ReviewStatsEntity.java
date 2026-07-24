package com.businessbook.backend.adapter.out.persistence.review;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * R2DBC entity for the review_stats table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("review_stats")
public class ReviewStatsEntity implements Persistable<UUID> {

    @Id
    private UUID id;

    @Transient
    @Builder.Default
    private boolean newEntity = true;

    @Column("reviewable_type")
    private String reviewableType;

    @Column("reviewable_id")
    private UUID reviewableId;

    @Column("total_reviews")
    private Integer totalReviews;

    @Column("average_rating")
    private BigDecimal averageRating;

    @Column("rating_1_count")
    private Integer rating1Count;

    @Column("rating_2_count")
    private Integer rating2Count;

    @Column("rating_3_count")
    private Integer rating3Count;

    @Column("rating_4_count")
    private Integer rating4Count;

    @Column("rating_5_count")
    private Integer rating5Count;

    @Column("last_review_at")
    private Instant lastReviewAt;

    @Column("updated_at")
    private Instant updatedAt;

    @Override
    public boolean isNew() {
        return newEntity || id == null;
    }
}
