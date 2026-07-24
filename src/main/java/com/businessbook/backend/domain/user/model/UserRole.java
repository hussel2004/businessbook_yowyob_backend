package com.businessbook.backend.domain.user.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing a user-role assignment.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserRole {

    private UUID id;
    private UUID userId;
    private UUID roleId;
    private UUID organizationId;
    private Instant grantedAt;
    private UUID grantedBy;
    private Instant expiresAt;

    /**
     * Check if this role assignment has expired.
     */
    public boolean isExpired() {
        return expiresAt != null && Instant.now().isAfter(expiresAt);
    }
}
