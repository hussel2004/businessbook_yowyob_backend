package com.businessbook.backend.infrastructure.event;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ReviewCreatedEvent extends DomainEvent {

    private UUID authorId;
    private String reviewableType;
    private UUID reviewableId;
    private Short rating;

    public ReviewCreatedEvent(UUID reviewId, UUID authorId, String reviewableType, UUID reviewableId, Short rating) {
        super("review.created", "review", reviewId);
        this.authorId = authorId;
        this.reviewableType = reviewableType;
        this.reviewableId = reviewableId;
        this.rating = rating;
    }

    public static ReviewCreatedEvent of(UUID reviewId, UUID authorId, String reviewableType, UUID reviewableId,
            Short rating) {
        return new ReviewCreatedEvent(reviewId, authorId, reviewableType, reviewableId, rating);
    }
}
