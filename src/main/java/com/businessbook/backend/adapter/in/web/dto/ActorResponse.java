package com.businessbook.backend.adapter.in.web.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for actor profile.
 */
public record ActorResponse(
        UUID id,
        UUID userId,
        String actorType,
        String displayName,
        String firstName,
        String lastName,
        String fullName,
        String bio,
        String avatarUrl,
        String avatarThumbnailUrl,
        String city,
        String countryCode,
        String languagePreference,
        String timezone,
        String accountType,
        Instant createdAt,
        Instant updatedAt) {
}
