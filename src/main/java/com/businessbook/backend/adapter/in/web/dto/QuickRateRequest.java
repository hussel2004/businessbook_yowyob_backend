package com.businessbook.backend.adapter.in.web.dto;

import java.util.UUID;

/**
 * Request DTO for quick rating.
 */
public record QuickRateRequest(
        String ratableType, // organization, branch, service
        UUID ratableId,
        Short rating // 1-5
) {
}
