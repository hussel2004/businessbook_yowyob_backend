package com.businessbook.backend.domain.contact.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Polymorphic domain model for addresses.
 * Can be associated with organizations, branches, or actors.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Address {

    private UUID id;

    // Polymorphism
    private String addressableType; // 'organization', 'branch', 'actor'
    private UUID addressableId;

    // Type
    private String addressType; // main, billing, shipping, etc.
    private String label;

    // Address components
    private String streetLine1;
    private String streetLine2;
    private String neighborhood;
    private String city;
    private String stateProvince;
    private String postalCode;
    private String poBox;
    private String countryCode;

    // Geolocation
    private BigDecimal latitude;
    private BigDecimal longitude;

    // African context - landmarks and directions
    private String landmark;
    private String directions;

    // Flags
    private Boolean isDefault;
    private Boolean isPublic;

    // Audit
    private Instant createdAt;
    private Instant updatedAt;

    /**
     * Check if this address has geolocation data.
     */
    public boolean hasGeolocation() {
        return latitude != null && longitude != null;
    }

    /**
     * Get the full formatted address string.
     */
    public String getFormattedAddress() {
        StringBuilder sb = new StringBuilder();
        if (streetLine1 != null)
            sb.append(streetLine1);
        if (streetLine2 != null)
            sb.append(", ").append(streetLine2);
        if (neighborhood != null)
            sb.append(", ").append(neighborhood);
        if (city != null)
            sb.append(", ").append(city);
        if (stateProvince != null)
            sb.append(", ").append(stateProvince);
        if (postalCode != null)
            sb.append(" ").append(postalCode);
        return sb.toString();
    }
}
