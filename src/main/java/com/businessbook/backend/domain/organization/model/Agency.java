package com.businessbook.backend.domain.organization.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import com.businessbook.backend.domain.contact.model.Address;
import com.businessbook.backend.domain.contact.model.ContactInfo;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Domain model representing an agency (location) of an organization.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Agency {

    private UUID id;
    private UUID organizationId;

    // Identity
    private String name;
    private String slug;
    private String description;

    // Type
    private String agencyType;
    private Boolean isHeadquarters;

    // Location
    // Location - Delegated to Address
    // private String city;
    // private String neighborhood;
    // private BigDecimal latitude;
    // private BigDecimal longitude;

    // Branding
    private String logoUrl;
    private String coverImageUrl;

    // Status
    private Boolean isActive;
    private Boolean isPublic;

    // Audit
    private Instant createdAt;
    private Instant updatedAt;
    private Instant deletedAt;

    // Relations
    private Address address;
    private List<ContactInfo> contacts;
    private java.util.List<OpeningHours> openingHours;
}
