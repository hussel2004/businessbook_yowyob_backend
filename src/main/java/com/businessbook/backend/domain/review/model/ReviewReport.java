package com.businessbook.backend.domain.review.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing a report on a review for moderation.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewReport {

    private UUID id;
    private UUID reviewId;
    private UUID reporterId;
    private String reason; // spam, offensive, fake, other
    private String description;
    private String status; // pending, reviewed, dismissed, action_taken
    private Instant reviewedAt;
    private UUID reviewedBy;
    private String actionTaken; // none, warning, hidden, deleted
    private String moderatorNotes;
    private Instant createdAt;

    /**
     * Status constants.
     */
    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_REVIEWED = "reviewed";
    public static final String STATUS_DISMISSED = "dismissed";
    public static final String STATUS_ACTION_TAKEN = "action_taken";

    /**
     * Reason constants.
     */
    public static final String REASON_SPAM = "spam";
    public static final String REASON_OFFENSIVE = "offensive";
    public static final String REASON_FAKE = "fake";
    public static final String REASON_OTHER = "other";

    /**
     * Check if the report is pending review.
     */
    public boolean isPending() {
        return STATUS_PENDING.equals(status);
    }
}
