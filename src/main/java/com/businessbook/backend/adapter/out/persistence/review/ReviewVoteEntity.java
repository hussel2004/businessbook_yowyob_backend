package com.businessbook.backend.adapter.out.persistence.review;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * R2DBC entity for the review_vote table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("review_vote")
public class ReviewVoteEntity {

    @Id
    private UUID id;

    @Column("review_id")
    private UUID reviewId;

    @Column("actor_id")
    private UUID actorId;

    @Column("vote_type")
    private String voteType;

    @Column("report_reason")
    private String reportReason;

    @Column("created_at")
    private Instant createdAt;
}
