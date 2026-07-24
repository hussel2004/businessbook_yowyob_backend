package com.businessbook.backend.adapter.in.web.dto;

import lombok.Data;

/**
 * Request DTO for updating a post.
 */
@Data
public class UpdatePostRequest {

    private String postType;
    private String title;
    private String content;
    private String excerpt;
    private String coverImageUrl;
    private Boolean isPinned;
    private Boolean isFeatured;
}
