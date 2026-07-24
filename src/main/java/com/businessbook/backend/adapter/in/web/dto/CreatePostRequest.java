package com.businessbook.backend.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Request DTO for creating a post.
 */
@Data
public class CreatePostRequest {

    private String postType = "update";

    private String title;

    @NotBlank(message = "Content is required")
    private String content;

    private String excerpt;

    private String coverImageUrl;

    private String mediaIds;
}
