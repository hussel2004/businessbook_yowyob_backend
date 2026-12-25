package com.businessbook.backend.adapter.out.persistence.service;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * R2DBC entity for the service table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("service")
public class ServiceEntity implements Persistable<UUID> {

    @Id
    private UUID id;

    @Transient
    @Builder.Default
    private boolean isNewEntity = true;

    @Column("organization_id")
    private UUID organizationId;

    @Column("agency_id")
    private UUID agencyId;

    @Column("category_id")
    private UUID categoryId;

    private String name;
    private String description;

    // Pricing
    @Column("price_type")
    private String priceType;

    @Column("price_min")
    private BigDecimal priceMin;

    @Column("price_max")
    private BigDecimal priceMax;

    private String currency;

    @Column("price_unit")
    private String priceUnit;

    // Duration
    @Column("duration_minutes")
    private Integer durationMinutes;

    @Column("order_mode")
    private String orderMode;

    // Status
    @Column("is_active")
    private Boolean isActive;

    @Column("is_featured")
    private Boolean isFeatured;

    // Image
    @Column("image_url")
    private String imageUrl;

    // Display
    @Column("display_order")
    private Integer displayOrder;

    // Audit
    @Column("created_at")
    private Instant createdAt;

    @Column("updated_at")
    private Instant updatedAt;

    @Override
    public boolean isNew() {
        return isNewEntity || id == null;
    }
}
