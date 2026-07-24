package com.businessbook.backend.adapter.in.web.dto;

import java.util.UUID;

public record ContactInfoResponse(
        UUID id,
        String contactableType,
        UUID contactableId,
        String contactType,
        String label,
        String value,
        Boolean isPrimary,
        Boolean isPublic,
        Boolean isVerified,
        Integer displayOrder) {
}
