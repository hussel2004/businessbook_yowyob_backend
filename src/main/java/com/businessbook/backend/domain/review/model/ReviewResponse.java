package com.businessbook.backend.domain.review.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing an owner's response to a review.
 * One response per review.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewResponse {

    private UUID id;
    private UUID reviewId;
    private UUID authorId; // Organization owner/member
    private String content;
    private String status; // visible, hidden
    private Boolean isEdited;
    private Instant editedAt;
    private Instant createdAt;
    private Instant updatedAt;

    /**
     * Status constants.
     */
    public static final String STATUS_VISIBLE = "visible";
    public static final String STATUS_HIDDEN = "hidden";

    /**
     * Check if the response is visible.
     */
    public boolean isVisible() {
        return STATUS_VISIBLE.equals(status);
    }
}
