package com.businessbook.backend.adapter.out.persistence.review;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * R2DBC entity for the rating_summary table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("rating_summary")
public class RatingSummaryEntity {

    @Id
    private UUID id;

    @Column("ratable_type")
    private String ratableType;

    @Column("ratable_id")
    private UUID ratableId;

    @Column("total_ratings")
    private Integer totalRatings;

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

    @Column("updated_at")
    private Instant updatedAt;
}
