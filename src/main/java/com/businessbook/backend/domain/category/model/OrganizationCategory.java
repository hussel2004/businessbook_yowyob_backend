package com.businessbook.backend.domain.category.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model for the organization-category relationship.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganizationCategory {

    private UUID id;
    private UUID organizationId;
    private UUID categoryId;

    private Boolean isPrimary;
    private Integer displayOrder;

    private Instant createdAt;
}
