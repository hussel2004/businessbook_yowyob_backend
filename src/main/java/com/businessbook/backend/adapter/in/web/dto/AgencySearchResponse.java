package com.businessbook.backend.adapter.in.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Response DTO for agency search results (for map display).
 */
public record AgencySearchResponse(
        UUID id,
        UUID organizationId,
        String organizationName,
        String organizationSlug,
        String name,
        String slug,
        String agencyType,
        Boolean isHeadquarters,
        String logoUrl,
        String coverImageUrl,
        AddressResponse address,
        String city,
        BigDecimal latitude,
        BigDecimal longitude,
        String categoryName,
        BigDecimal averageRating,
        Integer reviewCount,
        /** Commandes, réservations ou demandes de devis ouvertes sur le site */
        Boolean acceptsOrders) {
}
