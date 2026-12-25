package com.businessbook.backend.domain.service.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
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

    /** Façon d'obtenir le service : ORDER, BOOKING, QUOTE ou NONE ; vide, elle suit le modèle de l'activité. */
    private String orderMode;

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
     * Prix sans ambiguïté en francs CFA, zéro si c'est gratuit : le seul qu'on puisse commander directement.
     * Vide pour une fourchette, un « à partir de », un devis ou une autre devise.
     */
    public Optional<BigDecimal> unitPrice() {
        if (currency != null && !"XAF".equals(currency)) {
            return Optional.empty();
        }
        if ("free".equals(priceType)) {
            return Optional.of(BigDecimal.ZERO);
        }
        boolean fixed = priceType == null || "fixed".equals(priceType);
        boolean single = priceMin != null && priceMin.signum() >= 0
                && (priceMax == null || priceMax.compareTo(priceMin) == 0);
        return fixed && single ? Optional.of(priceMin) : Optional.empty();
    }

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
