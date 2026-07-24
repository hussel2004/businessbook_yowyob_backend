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

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * R2DBC entity for the review table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("review")
public class ReviewEntity implements Persistable<UUID> {

    @Id
    private UUID id;

    @Transient
    @Builder.Default
    private boolean newEntity = true;

    @Column("reviewable_type")
    private String reviewableType;

    @Column("reviewable_id")
    private UUID reviewableId;

    @Column("author_id")
    private UUID authorId;

    @Column("author_name")
    private String authorName;

    private Short rating;
    private String title;
    private String content;

    @Column("is_verified_purchase")
    private Boolean isVerifiedPurchase;

    @Column("visit_date")
    private LocalDate visitDate;

    private String status;

    @Column("moderated_at")
    private Instant moderatedAt;

    @Column("moderated_by")
    private UUID moderatedBy;

    @Column("moderation_reason")
    private String moderationReason;

    @Column("helpful_count")
    private Integer helpfulCount;

    @Column("not_helpful_count")
    private Integer notHelpfulCount;

    @Column("report_count")
    private Integer reportCount;

    @Column("created_at")
    private Instant createdAt;

    @Column("updated_at")
    private Instant updatedAt;

    @Column("deleted_at")
    private Instant deletedAt;

    @Override
    public boolean isNew() {
        return newEntity || id == null;
    }
}
