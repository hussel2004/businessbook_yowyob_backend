package com.businessbook.backend.adapter.out.persistence.organization;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * R2DBC entity for the organization table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("organization")
public class OrganizationEntity {

    @Id
    private UUID id;

    @Column("owner_id")
    private UUID ownerId;

    // Identity
    private String code;

    @Column("long_name")
    private String longName;

    @Column("short_name")
    private String shortName; // Abbreviation or common name

    private String slug;
    private String tagline;
    private String description;

    // Branding
    @Column("logo_url")
    private String logoUrl;

    @Column("logo_thumbnail_url")
    private String logoThumbnailUrl;

    @Column("cover_image_url")
    private String coverImageUrl;

    // Legal
    @Column("legal_form")
    private String legalForm;

    @Column("registration_number")
    private String registrationNumber;

    @Column("tax_number")
    private String taxNumber;

    @Column("year_founded")
    private Integer yearFounded;

    // Business info
    @Column("employee_count_range")
    private String employeeCountRange;

    @Column("annual_revenue_range")
    private String annualRevenueRange;

    private BigDecimal capital;

    @Column("website_url")
    private String websiteUrl;

    // Languages and payments
    @Column("spoken_languages")
    private String spokenLanguages;

    @Column("accepted_payment_methods")
    private String acceptedPaymentMethods;

    // Status
    private String status;

    @Column("is_verified")
    private Boolean isVerified;

    @Column("verified_at")
    private Instant verifiedAt;

    @Column("verified_by")
    private UUID verifiedBy;

    // Premium features
    @Column("is_featured")
    private Boolean isFeatured;

    @Column("featured_until")
    private Instant featuredUntil;

    // SEO
    private String keywords;

    // Kernel sync
    @Column("kernel_org_id")
    private UUID kernelOrgId;

    // Profile completion
    @Column("profile_completion_pct")
    private Integer profileCompletionPct;

    // Audit
    @Column("created_at")
    private Instant createdAt;

    @Column("updated_at")
    private Instant updatedAt;

    @Column("deleted_at")
    private Instant deletedAt;
}
