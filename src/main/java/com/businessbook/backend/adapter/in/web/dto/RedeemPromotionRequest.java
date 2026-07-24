package com.businessbook.backend.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Request DTO for redeeming a promotion.
 */
@Data
public class RedeemPromotionRequest {

    @NotBlank(message = "Promo code is required")
    private String promoCode;
}
