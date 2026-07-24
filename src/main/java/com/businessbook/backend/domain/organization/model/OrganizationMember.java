package com.businessbook.backend.domain.organization.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing an organization member.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizationMember {

    private UUID id;
    private UUID organizationId;
    private UUID actorId;

    // Role
    private String role;
    private String title;

    // Status
    private String status;
    private Instant invitedAt;
    private Instant joinedAt;

    // Permissions
    private Boolean canEdit;
    private Boolean canPublish;
    private Boolean canManageMembers;

    // Audit
    private Instant createdAt;
    private Instant updatedAt;

    /**
     * Check if member is active.
     */
    public boolean isActive() {
        return "active".equals(status);
    }

    /**
     * Check if member is an admin.
     */
    public boolean isAdmin() {
        return "admin".equals(role) || "owner".equals(role);
    }
}
