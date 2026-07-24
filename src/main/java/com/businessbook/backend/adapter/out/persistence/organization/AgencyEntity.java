package com.businessbook.backend.adapter.out.persistence.organization;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * R2DBC entity for the agency table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("agency")
public class AgencyEntity {

    @Id
    private UUID id;

    @Column("organization_id")
    private UUID organizationId;

    // Identity
    private String name;
    private String slug;
    private String description;

    // Type
    @Column("agency_type")
    private String agencyType;

    @Column("is_headquarters")
    private Boolean isHeadquarters;

    // Location
    // Location
    // Delegated to Address table via polymerization

    // Branding
    @Column("logo_url")
    private String logoUrl;

    @Column("cover_image_url")
    private String coverImageUrl;

    // Status
    @Column("is_active")
    private Boolean isActive;

    @Column("is_public")
    private Boolean isPublic;

    // Audit
    @Column("created_at")
    private Instant createdAt;

    @Column("updated_at")
    private Instant updatedAt;

    @Column("deleted_at")
    private Instant deletedAt;
}
