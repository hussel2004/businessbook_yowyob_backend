package com.businessbook.backend.adapter.in.web.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for a post.
 */
@Data
@Builder
public class PostResponse {

    private UUID id;
    private UUID organizationId;
    private UUID authorId;
    private String postType;
    private String title;
    private String slug;
    private String content;
    private String excerpt;
    private String coverImageUrl;
    private String status;
    private Instant publishedAt;
    private Boolean isPinned;
    private Boolean isFeatured;
    private Integer viewsCount;
    private Integer likesCount;
    private Integer commentsCount;
    private Integer sharesCount;
    private Instant createdAt;
    private Instant updatedAt;
    private Boolean hasLiked; // Whether current user has liked this post
}
