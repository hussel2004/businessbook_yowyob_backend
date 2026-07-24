package com.businessbook.backend.adapter.out.persistence.post;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * R2DBC entity for posts table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("post")
public class PostEntity implements Persistable<UUID> {

    @Id
    private UUID id;

    @Transient
    @Builder.Default
    private boolean isNewEntity = true;

    @Column("organization_id")
    private UUID organizationId;

    @Column("author_id")
    private UUID authorId;

    @Column("post_type")
    private String postType;

    private String title;
    private String slug;
    private String content;
    private String excerpt;

    @Column("cover_image_url")
    private String coverImageUrl;

    @Column("media_ids")
    private String mediaIds;

    private String status;

    @Column("published_at")
    private Instant publishedAt;

    @Column("is_pinned")
    private Boolean isPinned;

    @Column("is_featured")
    private Boolean isFeatured;

    @Column("views_count")
    private Integer viewsCount;

    @Column("likes_count")
    private Integer likesCount;

    @Column("comments_count")
    private Integer commentsCount;

    @Column("shares_count")
    private Integer sharesCount;

    @Column("created_at")
    private Instant createdAt;

    @Column("updated_at")
    private Instant updatedAt;

    @Column("deleted_at")
    private Instant deletedAt;

    @Override
    public boolean isNew() {
        return isNewEntity || id == null;
    }
}
