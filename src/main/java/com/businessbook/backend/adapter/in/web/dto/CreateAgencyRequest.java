package com.businessbook.backend.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Request DTO for creating a branch.
 */
public record CreateAgencyRequest(
        @NotBlank(message = "Name is required") @Size(max = 255, message = "Name must be at most 255 characters") String name,

        String description,

        @Size(max = 50, message = "Agency type must be at most 50 characters") String agencyType,

        Boolean isHeadquarters,

        @Size(max = 500, message = "Logo URL must be at most 500 characters") String logoUrl,

        @Size(max = 500, message = "Cover image URL must be at most 500 characters") String coverImageUrl,

        CreateAddressRequest address,

        java.util.List<CreateContactInfoRequest> contacts) {
}
