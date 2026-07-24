package com.businessbook.backend.domain.contact.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Polymorphic domain model for contact information.
 * Can be associated with organizations, branches, or actors.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContactInfo {

    private UUID id;

    // Polymorphism
    private String contactableType; // 'organization', 'branch', 'actor'
    private UUID contactableId;

    // Contact details
    private String contactType; // phone, email, whatsapp, facebook, instagram, twitter, linkedin, website
    private String label;
    private String value;

    // Flags
    private Boolean isPrimary;
    private Boolean isPublic;
    private Boolean isVerified;

    // Display
    private Integer displayOrder;

    // Audit
    private Instant createdAt;
    private Instant updatedAt;

    /**
     * Check if this is a phone contact type.
     */
    public boolean isPhone() {
        return "phone".equals(contactType) || "whatsapp".equals(contactType);
    }

    /**
     * Check if this is an email contact type.
     */
    public boolean isEmail() {
        return "email".equals(contactType);
    }

    /**
     * Check if this is a social media contact type.
     */
    public boolean isSocialMedia() {
        return "facebook".equals(contactType) || "instagram".equals(contactType)
                || "twitter".equals(contactType) || "linkedin".equals(contactType);
    }
}
