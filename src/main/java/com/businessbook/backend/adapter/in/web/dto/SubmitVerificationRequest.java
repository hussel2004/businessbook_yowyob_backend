package com.businessbook.backend.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Request DTO for submitting a verification document.
 */
@Data
public class SubmitVerificationRequest {

    @NotNull(message = "Organization ID is required")
    private UUID organizationId;

    @NotBlank(message = "Document type is required")
    private String documentType;

    private String documentNumber;

    @NotBlank(message = "File URL is required")
    private String fileUrl;

    private String fileName;

    private LocalDate issueDate;

    private LocalDate expiryDate;

    private String issuingAuthority;
}
