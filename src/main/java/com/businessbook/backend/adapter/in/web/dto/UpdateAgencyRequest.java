package com.businessbook.backend.adapter.in.web.dto;

import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Request DTO for updating a branch.
 */
public record UpdateAgencyRequest(
        @Size(max = 255, message = "Name must be at most 255 characters") String name,

        String description,

        @Size(max = 50, message = "Agency type must be at most 50 characters") String agencyType,

        Boolean isHeadquarters,

        @Size(max = 500, message = "Logo URL must be at most 500 characters") String logoUrl,

        @Size(max = 500, message = "Cover image URL must be at most 500 characters") String coverImageUrl,

        Boolean isActive,

        Boolean isPublic,

        UpdateAddressRequest address,

        java.util.List<UpdateContactInfoRequest> contacts) {
}
