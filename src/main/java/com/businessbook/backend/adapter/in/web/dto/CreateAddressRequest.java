package com.businessbook.backend.adapter.in.web.dto;

import java.math.BigDecimal;

public record CreateAddressRequest(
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
                Boolean isPublic) {
}
