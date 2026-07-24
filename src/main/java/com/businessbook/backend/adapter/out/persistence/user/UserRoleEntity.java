package com.businessbook.backend.adapter.out.persistence.user;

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
 * R2DBC entity for the user_role junction table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("user_role")
public class UserRoleEntity {

    @Id
    private UUID id;

    @Column("user_id")
    private UUID userId;

    @Column("role_id")
    private UUID roleId;

    @Column("organization_id")
    private UUID organizationId;

    @Column("granted_at")
    private Instant grantedAt;

    @Column("granted_by")
    private UUID grantedBy;

    @Column("expires_at")
    private Instant expiresAt;
}
