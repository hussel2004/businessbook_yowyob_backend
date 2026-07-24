package com.businessbook.backend.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for creating/updating an award.
 */
public record AwardRequest(
        @NotBlank(message = "Award name is required") @Size(max = 255, message = "Name must be less than 255 characters") String name,

        Integer year,

        @Size(max = 2000, message = "Description must be less than 2000 characters") String description,

        String imageUrl,

        Integer displayOrder) {
}
