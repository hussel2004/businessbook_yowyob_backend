package com.businessbook.backend.adapter.in.web.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Request DTO for updating a promotion.
 */
@Data
public class UpdatePromotionRequest {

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
    private Boolean isFeatured;
}
