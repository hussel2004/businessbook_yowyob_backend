package com.businessbook.backend.adapter.out.persistence.organization;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * R2DBC entity for the organization_member table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("organization_member")
public class OrganizationMemberEntity {

    @Id
    private UUID id;

    @Column("organization_id")
    private UUID organizationId;

    @Column("actor_id")
    private UUID actorId;

    // Role
    private String role;
    private String title;

    // Status
    private String status;

    @Column("invited_at")
    private Instant invitedAt;

    @Column("joined_at")
    private Instant joinedAt;

    // Permissions
    @Column("can_edit")
    private Boolean canEdit;

    @Column("can_publish")
    private Boolean canPublish;

    @Column("can_manage_members")
    private Boolean canManageMembers;

    // Audit
    @Column("created_at")
    private Instant createdAt;

    @Column("updated_at")
    private Instant updatedAt;
}
