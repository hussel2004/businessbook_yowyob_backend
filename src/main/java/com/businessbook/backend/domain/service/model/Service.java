package com.businessbook.backend.domain.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing a service offered by an organization.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Service {

    private UUID id;
    private UUID organizationId;
    private UUID agencyId;
    private UUID categoryId;

    // Basic info
    private String name;
    private String description;

    // Pricing
    private String priceType; // fixed, range, hourly, negotiable
    private BigDecimal priceMin;
    private BigDecimal priceMax;
    private String currency;
    private String priceUnit; // per_hour, per_session, per_item, etc.

    // Duration
    private Integer durationMinutes;

    // Status
    private Boolean isActive;
    private Boolean isFeatured;

    // Image
    private String imageUrl;

    // Display
    private Integer displayOrder;

    // Audit
    private Instant createdAt;
    private Instant updatedAt;

    /**
     * Get a display-friendly price string.
     */
    public String getDisplayPrice() {
        if (priceMin == null) {
            return "Price on request";
        }
        if (priceMax != null && !priceMax.equals(priceMin)) {
            return String.format("%s %s - %s %s", priceMin, currency, priceMax, currency);
        }
        return String.format("%s %s", priceMin, currency);
    }
}
