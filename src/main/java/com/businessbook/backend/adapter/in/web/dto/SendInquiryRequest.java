package com.businessbook.backend.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;

import lombok.Data;

import java.util.UUID;

/**
 * Request DTO for sending an inquiry.
 */
@Data
public class SendInquiryRequest {

    private UUID organizationId;

    private UUID agencyId;

    private String name;

    private String email;

    private String phone;

    private String subject;

    @NotBlank(message = "Message is required")
    private String message;

    private String inquiryType = "general";
}
