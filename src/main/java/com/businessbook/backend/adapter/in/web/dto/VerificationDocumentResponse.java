package com.businessbook.backend.adapter.in.web.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Response DTO for a verification document.
 */
@Data
@Builder
public class VerificationDocumentResponse {

    private UUID id;
    private UUID organizationId;
    private String organizationName;
    private String organizationSlug;
    private String documentType;
    private String documentNumber;
    private String fileUrl;
    private String fileName;
    private LocalDate issueDate;
    private LocalDate expiryDate;
    private String issuingAuthority;
    private String status;
    private String notes;
    private Instant createdAt;
    private Instant updatedAt;
}
