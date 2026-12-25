package com.businessbook.backend.adapter.in.web.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for a promotion.
 */
@Data
@Builder
public class PromotionResponse {

    private UUID id;
    private UUID organizationId;
    private String organizationName;
    private String organizationSlug;
    private String organizationLogo;
    private UUID agencyId;
    private String title;
    private String description;
    private String promoType;
    private String discountType;
    private BigDecimal discountValue;
    private String promoCode;
    private String imageUrl;
    private String termsConditions;
    private Instant startDate;
    private Instant endDate;
    private Integer maxUses;
    private Integer currentUses;
    private String status;
    private Boolean isFeatured;
    private Boolean isRedeemable;
    private Integer viewsCount;
    private Integer savesCount;
    private Instant createdAt;
    private Instant updatedAt;
}
