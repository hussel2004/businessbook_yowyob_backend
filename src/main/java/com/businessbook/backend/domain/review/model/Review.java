package com.businessbook.backend.domain.review.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Domain model representing a review for an organization, branch, or service.
 * Uses polymorphic pattern (reviewable_type/reviewable_id) to support multiple
 * targets.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Review {

    private UUID id;

    // Polymorphic target (organization, branch, service)
    private String reviewableType;
    private UUID reviewableId;

    // Author information
    private UUID authorId;
    private String authorName;

    // Review content
    private Short rating; // 1-5 stars
    private String title;
    private String content;

    // Verification
    private Boolean isVerifiedPurchase;
    private LocalDate visitDate;

    // Moderation
    private String status; // pending, published, flagged, rejected, deleted
    private Instant moderatedAt;
    private UUID moderatedBy;
    private String moderationReason;

    // Engagement counters (denormalized)
    private Integer helpfulCount;
    private Integer notHelpfulCount;
    private Integer reportCount;

    // Audit
    private Instant createdAt;
    private Instant updatedAt;
    private Instant deletedAt;

    /**
     * Review status constants.
     */
    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_PUBLISHED = "published";
    public static final String STATUS_FLAGGED = "flagged";
    public static final String STATUS_REJECTED = "rejected";
    public static final String STATUS_DELETED = "deleted";

    /**
     * Reviewable type constants.
     */
    public static final String TYPE_ORGANIZATION = "organization";
    public static final String TYPE_BRANCH = "branch";
    public static final String TYPE_SERVICE = "service";

    /**
     * Check if the review is published and visible.
     */
    public boolean isPublished() {
        return STATUS_PUBLISHED.equals(status) && deletedAt == null;
    }

    /**
     * Check if the review needs moderation.
     */
    public boolean needsModeration() {
        return STATUS_PENDING.equals(status) || STATUS_FLAGGED.equals(status);
    }
}
