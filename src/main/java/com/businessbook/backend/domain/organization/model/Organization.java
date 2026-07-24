package com.businessbook.backend.domain.organization.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import com.businessbook.backend.domain.contact.model.ContactInfo;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Domain model representing an organization (business).
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class Organization {

    private UUID id;
    private UUID ownerId;

    // Identity
    private String code;
    private String longName;
    private String shortName;
    private String slug;
    private String tagline;
    private String description;

    // Branding
    private String logoUrl;
    private String logoThumbnailUrl;
    private String coverImageUrl;

    // Legal
    private String legalForm;
    private String registrationNumber;
    private String taxNumber;
    private Integer yearFounded;

    // Business info
    private String employeeCountRange;
    private String annualRevenueRange;
    private BigDecimal capital;
    private String websiteUrl;

    // Languages and payments (JSON arrays stored as text)
    private String spokenLanguages;
    private String acceptedPaymentMethods;

    // Status
    private String status;
    private Boolean isVerified;
    private Instant verifiedAt;
    private UUID verifiedBy;

    // Premium features
    private Boolean isFeatured;
    private Instant featuredUntil;

    // SEO
    private String keywords;
    private java.util.List<String> categories; // Slugs
    private java.util.List<java.util.UUID> categoryIds; // IDs

    // Contact & Address (Aggregates)

    private List<ContactInfo> contacts;

    // Profile completion
    private Integer profileCompletionPct;

    // Kernel sync
    private UUID kernelOrgId;

    // Audit
    private Instant createdAt;
    private Instant updatedAt;
    private Instant deletedAt;

    /**
     * Check if the organization is active.
     */
    public boolean isActive() {
        return "active".equals(status) && deletedAt == null;
    }

    /**
     * Check if the organization is pending approval.
     */
    public boolean isPending() {
        return "pending".equals(status);
    }
}
