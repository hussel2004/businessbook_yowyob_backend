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
 * R2DBC entity for the review_report table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("review_report")
public class ReviewReportEntity {

    @Id
    private UUID id;

    @Column("review_id")
    private UUID reviewId;

    @Column("reporter_id")
    private UUID reporterId;

    private String reason;
    private String description;
    private String status;

    @Column("reviewed_at")
    private Instant reviewedAt;

    @Column("reviewed_by")
    private UUID reviewedBy;

    @Column("action_taken")
    private String actionTaken;

    @Column("moderator_notes")
    private String moderatorNotes;

    @Column("created_at")
    private Instant createdAt;
}
