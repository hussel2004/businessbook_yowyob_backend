package com.businessbook.backend.adapter.out.persistence.post;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * R2DBC entity for post_like table.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("post_like")
public class PostLikeEntity {

    @Id
    private UUID id;

    @Column("post_id")
    private UUID postId;

    @Column("actor_id")
    private UUID actorId;

    @Column("created_at")
    private Instant createdAt;
}
