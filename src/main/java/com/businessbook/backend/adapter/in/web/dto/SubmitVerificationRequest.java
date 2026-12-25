package com.businessbook.backend.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDate;

/**
 * Request DTO for submitting a verification document.
 */
@Data
public class SubmitVerificationRequest {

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
