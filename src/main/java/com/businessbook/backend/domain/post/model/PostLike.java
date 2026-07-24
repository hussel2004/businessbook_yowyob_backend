package com.businessbook.backend.domain.post.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model representing a like on a post.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PostLike {

    private UUID id;
    private UUID postId;
    private UUID actorId;
    private Instant createdAt;
}
