package com.businessbook.backend.adapter.in.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record AddressResponse(
        UUID id,
        String addressableType,
        UUID addressableId,
        String addressType,
        String label,
        String streetLine1,
        String streetLine2,
        String neighborhood,
        String city,
        String stateProvince,
        String postalCode,
        String poBox,
        String countryCode,
        BigDecimal latitude,
        BigDecimal longitude,
        String landmark,
        String directions,
        Boolean isDefault,
        Boolean isPublic,
        String formattedAddress) {
}
