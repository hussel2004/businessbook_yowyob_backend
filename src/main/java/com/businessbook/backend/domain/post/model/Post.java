package com.businessbook.backend.domain.post.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

import java.util.UUID;

/**
 * Domain model representing a post/article created by an organization.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Post {

    private UUID id;
    private UUID organizationId;
    private UUID authorId;

    // Post type (update, news, blog, announcement, event)
    private String postType;

    // Content
    private String title;
    private String slug;
    private String content;
    private String excerpt;
    private String coverImageUrl;

    // Media attachments (comma-separated UUIDs)
    private String mediaIds;

    // Status (draft, published, archived)
    private String status;
    private Instant publishedAt;

    // Display flags
    private Boolean isPinned;
    private Boolean isFeatured;

    // Engagement counters (denormalized)
    private Integer viewsCount;
    private Integer likesCount;
    private Integer commentsCount;
    private Integer sharesCount;

    // Audit
    private Instant createdAt;
    private Instant updatedAt;
    private Instant deletedAt;

    // Constants
    public static final String TYPE_UPDATE = "update";
    public static final String TYPE_NEWS = "news";
    public static final String TYPE_BLOG = "blog";
    public static final String TYPE_ANNOUNCEMENT = "announcement";
    public static final String TYPE_EVENT = "event";

    public static final String STATUS_DRAFT = "draft";
    public static final String STATUS_PUBLISHED = "published";
    public static final String STATUS_ARCHIVED = "archived";

    public boolean isPublished() {
        return STATUS_PUBLISHED.equals(status) && deletedAt == null;
    }

    public boolean isDraft() {
        return STATUS_DRAFT.equals(status);
    }
}
