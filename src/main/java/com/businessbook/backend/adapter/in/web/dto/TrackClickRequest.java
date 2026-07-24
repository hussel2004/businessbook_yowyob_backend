package com.businessbook.backend.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record TrackClickRequest(
        @NotBlank String targetType,
        @NotNull UUID targetId,
        @NotBlank String clickType, // phone, website, whatsapp, email, directions
        String sessionId) {
}
