package com.businessbook.backend.adapter.out.persistence.promotion;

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
 * R2DBC entity for promotion table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("promotion")
public class PromotionEntity implements Persistable<UUID> {

    @Id
    private UUID id;

    @Transient
    @Builder.Default
    private boolean isNewEntity = true;

    @Column("organization_id")
    private UUID organizationId;

    @Column("agency_id")
    private UUID agencyId;

    private String title;
    private String description;

    @Column("promo_type")
    private String promoType;

    @Column("discount_type")
    private String discountType;

    @Column("discount_value")
    private BigDecimal discountValue;

    @Column("promo_code")
    private String promoCode;

    @Column("image_url")
    private String imageUrl;

    @Column("terms_conditions")
    private String termsConditions;

    @Column("start_date")
    private Instant startDate;

    @Column("end_date")
    private Instant endDate;

    @Column("max_uses")
    private Integer maxUses;

    @Column("current_uses")
    private Integer currentUses;

    private String status;

    @Column("is_featured")
    private Boolean isFeatured;

    @Column("views_count")
    private Integer viewsCount;

    @Column("saves_count")
    private Integer savesCount;

    @Column("created_at")
    private Instant createdAt;

    @Column("updated_at")
    private Instant updatedAt;

    @Override
    public boolean isNew() {
        return isNewEntity || id == null;
    }
}
