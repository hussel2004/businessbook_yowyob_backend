package com.businessbook.backend.adapter.in.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateServiceRequest(
        UUID agencyId,
        UUID categoryId,
        String name,
        String description,
        String priceType,
        BigDecimal priceMin,
        BigDecimal priceMax,
        String currency,
        String priceUnit,
        Integer durationMinutes,
        String imageUrl,
        Boolean isActive,
        String orderMode) {
}
