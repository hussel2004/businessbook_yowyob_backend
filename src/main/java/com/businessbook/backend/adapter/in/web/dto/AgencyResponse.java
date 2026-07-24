package com.businessbook.backend.adapter.in.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for branch.
 */
public record AgencyResponse(
        UUID id,
        UUID organizationId,
        String name,
        String slug,
        String description,
        String agencyType,
        Boolean isHeadquarters,
        String logoUrl,
        String coverImageUrl,
        Boolean isActive,
        Boolean isPublic,
        Instant createdAt,
        Instant updatedAt,
        AddressResponse address,
        java.util.List<ContactInfoResponse> contacts,
        java.util.List<OpeningHoursResponse> openingHours) {
}
