package com.businessbook.backend.adapter.out.persistence.category;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * R2DBC entity for the organization_category junction table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("organization_category")
public class OrganizationCategoryEntity implements Persistable<UUID> {

    @Id
    private UUID id;

    @Column("organization_id")
    private UUID organizationId;

    @Column("category_id")
    private UUID categoryId;

    @Column("is_primary")
    private Boolean isPrimary;

    @Column("display_order")
    private Integer displayOrder;

    @Column("created_at")
    private Instant createdAt;

    @Transient
    @Builder.Default
    private boolean isNewEntity = true;

    @Override
    public boolean isNew() {
        return isNewEntity || id == null;
    }
}
