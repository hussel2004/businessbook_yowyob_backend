package com.businessbook.backend.domain.promotion.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing a promotion/discount offer from an organization.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Promotion {

    private UUID id;
    private UUID organizationId;
    private UUID agencyId; // Optional, if limited to a specific agency

    // Promo details
    private String title;
    private String description;
    private String promoType; // discount, bogo, freebie, bundle
    private String discountType; // percentage, fixed_amount, buy_x_get_y
    private BigDecimal discountValue;
    private String promoCode;

    // Display
    private String imageUrl;
    private String termsConditions;

    // Validity
    private Instant startDate;
    private Instant endDate;

    // Usage limits
    private Integer maxUses;
    private Integer currentUses;

    // Status
    private String status; // draft, active, paused, expired
    private Boolean isFeatured;

    // Engagement (denormalized)
    private Integer viewsCount;
    private Integer savesCount;

    // Audit
    private Instant createdAt;
    private Instant updatedAt;

    // Constants
    public static final String TYPE_DISCOUNT = "discount";
    public static final String TYPE_BOGO = "bogo"; // Buy One Get One
    public static final String TYPE_FREEBIE = "freebie";
    public static final String TYPE_BUNDLE = "bundle";

    public static final String DISCOUNT_PERCENTAGE = "percentage";
    public static final String DISCOUNT_FIXED = "fixed_amount";

    public static final String STATUS_DRAFT = "draft";
    public static final String STATUS_ACTIVE = "active";
    public static final String STATUS_PAUSED = "paused";
    public static final String STATUS_EXPIRED = "expired";

    /**
     * Check if promotion is currently active and valid.
     */
    public boolean isActive() {
        Instant now = Instant.now();
        return STATUS_ACTIVE.equals(status)
                && startDate != null && startDate.isBefore(now)
                && endDate != null && endDate.isAfter(now)
                && (maxUses == null || currentUses < maxUses);
    }

    /**
     * Check if promotion can be redeemed.
     */
    public boolean canRedeem() {
        return isActive() && (maxUses == null || currentUses < maxUses);
    }
}
