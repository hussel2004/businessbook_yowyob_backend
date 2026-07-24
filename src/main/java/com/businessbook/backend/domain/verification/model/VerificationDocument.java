package com.businessbook.backend.domain.verification.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Domain model representing a verification document uploaded by an
 * organization.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VerificationDocument {

    private UUID id;
    private UUID organizationId;

    // Document details
    private String documentType; // business_license, tax_id, utility_bill, incorporation, other
    private String documentNumber;
    private String fileUrl;
    private String fileName;

    // Validity
    private LocalDate issueDate;
    private LocalDate expiryDate;
    private String issuingAuthority;

    // Status
    private String status; // pending, approved, rejected
    private String notes; // Admin notes

    // Uploader
    private UUID uploadedBy;

    // Audit
    private Instant createdAt;
    private Instant updatedAt;

    // Constants
    public static final String TYPE_BUSINESS_LICENSE = "business_license";
    public static final String TYPE_TAX_ID = "tax_id";
    public static final String TYPE_UTILITY_BILL = "utility_bill";
    public static final String TYPE_INCORPORATION = "incorporation";
    public static final String TYPE_OTHER = "other";

    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_APPROVED = "approved";
    public static final String STATUS_REJECTED = "rejected";

    public boolean isPending() {
        return STATUS_PENDING.equals(status);
    }

    public boolean isApproved() {
        return STATUS_APPROVED.equals(status);
    }

    public boolean isExpired() {
        return expiryDate != null && expiryDate.isBefore(LocalDate.now());
    }
}
