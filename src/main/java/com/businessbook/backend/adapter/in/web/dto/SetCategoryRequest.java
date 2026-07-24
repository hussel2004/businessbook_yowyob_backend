package com.businessbook.backend.adapter.in.web.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Request DTO for setting the category of an organization.
 */
public record SetCategoryRequest(
        @NotNull(message = "Category ID is required") UUID categoryId) {
}
