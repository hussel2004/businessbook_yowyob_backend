package com.businessbook.backend.adapter.in.web.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for current user info.
 */
public record UserInfoResponse(
                UUID id,
                UUID actorId,
                String email,
                String displayName,
                String firstName,
                String lastName,
                String avatarUrl,
                boolean emailVerified,
                Instant createdAt,
                String role,
                String accountType,
                String languagePreference,
                boolean isActive) {
}
