package com.businessbook.backend.domain.post.port.out;

import com.businessbook.backend.domain.post.model.PostLike;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Repository port for PostLike persistence.
 */
public interface PostLikeRepository {

    Mono<PostLike> save(PostLike postLike);

    Mono<PostLike> findByPostIdAndActorId(UUID postId, UUID actorId);

    Mono<Void> deleteByPostIdAndActorId(UUID postId, UUID actorId);

    Mono<Long> countByPostId(UUID postId);

    Mono<Boolean> existsByPostIdAndActorId(UUID postId, UUID actorId);
}
