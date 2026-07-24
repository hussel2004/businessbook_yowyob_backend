package com.businessbook.backend.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Request DTO for creating a promotion.
 */
@Data
public class CreatePromotionRequest {

    private UUID agencyId;

    @NotBlank(message = "Title is required")
    private String title;

    private String description;

    private String promoType = "discount";

    private String discountType;

    private BigDecimal discountValue;

    private String promoCode;

    private String imageUrl;

    private String termsConditions;

    @NotNull(message = "Start date is required")
    private Instant startDate;

    @NotNull(message = "End date is required")
    private Instant endDate;

    private Integer maxUses;
}
