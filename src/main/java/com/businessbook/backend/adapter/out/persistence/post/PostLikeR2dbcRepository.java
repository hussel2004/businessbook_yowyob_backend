package com.businessbook.backend.adapter.out.persistence.post;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for PostLike entities.
 */
@Repository
public interface PostLikeR2dbcRepository extends R2dbcRepository<PostLikeEntity, UUID> {

    Mono<PostLikeEntity> findByPostIdAndActorId(UUID postId, UUID actorId);

    @Query("DELETE FROM post_like WHERE post_id = :postId AND actor_id = :actorId")
    Mono<Void> deleteByPostIdAndActorId(UUID postId, UUID actorId);

    Mono<Long> countByPostId(UUID postId);

    Mono<Boolean> existsByPostIdAndActorId(UUID postId, UUID actorId);
}
