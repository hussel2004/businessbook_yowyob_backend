package com.businessbook.backend.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request DTO for uploading avatar.
 */
public record UploadAvatarRequest(
        @NotBlank(message = "Avatar URL is required") String avatarUrl,

        String thumbnailUrl) {
}
