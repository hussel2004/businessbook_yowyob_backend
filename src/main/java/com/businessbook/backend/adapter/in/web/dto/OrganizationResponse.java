package com.businessbook.backend.adapter.in.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for organization.
 */
public record OrganizationResponse(
        UUID id,
        UUID ownerId,
        String code,
        String longName,
        String shortName,
        String slug,
        String tagline,
        String description,
        String logoUrl,
        String logoThumbnailUrl,
        String coverImageUrl,
        String legalForm,
        String registrationNumber,
        String taxNumber,
        Integer yearFounded,
        String employeeCountRange,
        String annualRevenueRange,
        BigDecimal capital,
        String websiteUrl,
        String spokenLanguages,
        String acceptedPaymentMethods,
        String status,
        Boolean isVerified,
        Instant verifiedAt,
        Boolean isFeatured,
        Instant featuredUntil,
        String keywords,
        UUID categoryId,
        Integer profileCompletionPct,
        Instant createdAt,
        Instant updatedAt,
        java.util.List<ContactInfoResponse> contacts) {
}
