package com.businessbook.backend.adapter.in.web.dto;

import java.util.UUID;

/**
 * Response DTO for organization awards.
 */
public record AwardResponse(
        UUID id,
        UUID organizationId,
        String name,
        Integer year,
        String description,
        String imageUrl,
        Integer displayOrder) {
}
