package com.businessbook.backend.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Response DTO for a review.
 */
public record ReviewResponse(
                UUID id,
                String reviewableType,
                @JsonProperty("organizationId") UUID reviewableId,
                @JsonProperty("actorId") UUID authorId,
                @JsonProperty("actorName") String authorName,
                @JsonProperty("actorAvatar") String authorAvatar,
                Short rating,
                String title,
                String content,
                Boolean isVerifiedPurchase,
                LocalDate visitDate,
                String status,
                Integer helpfulCount,
                @JsonProperty("unhelpfulCount") Integer notHelpfulCount,
                Instant createdAt,
                Instant updatedAt,
                UUID responseId,
                @JsonProperty("responseContent") String responseText,
                @JsonProperty("responseDate") Instant responseCreatedAt,
                /** Vote du visiteur connecté : helpful, unhelpful ou null. */
                String userVote) {
        /**
         * Nested response details.
         */
        public record ReviewResponseDetails(
                        UUID id,
                        UUID authorId,
                        String content,
                        Boolean isEdited,
                        Instant createdAt) {
        }
}
