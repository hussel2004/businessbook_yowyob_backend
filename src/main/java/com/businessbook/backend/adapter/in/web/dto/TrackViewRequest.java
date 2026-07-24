package com.businessbook.backend.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record TrackViewRequest(
        @NotBlank String targetType,
        @NotNull UUID targetId,
        String sessionId,
        String referrer,
        String utmSource,
        String utmMedium,
        String utmCampaign) {
}
