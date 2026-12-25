package com.businessbook.backend.domain.search.model;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
public class SearchOrganizationCriteria {
    private String query;
    private String categoryId; // Can be slug or UUID, but using ID for strictness if possible, or slug if
                               // easier from frontend
    private String city;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private Double radiusKm;
    private Boolean isVerified;
    private Boolean isFeatured;
    /** Seulement celles qui reçoivent commandes, réservations ou demandes de devis sur le site */
    private Boolean acceptsOrders;
    /** relevance (défaut), rating, name ou newest */
    private String sort;

    // Pagination
    @Builder.Default
    private int page = 0;

    @Builder.Default
    private int size = 20;

    public boolean hasLocation() {
        return latitude != null && longitude != null && radiusKm != null;
    }
}
