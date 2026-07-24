package com.businessbook.backend.adapter.out.persistence.post;

import com.businessbook.backend.domain.post.model.PostLike;
import com.businessbook.backend.domain.post.port.out.PostLikeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Persistence adapter implementing PostLikeRepository port.
 */
@Component
@RequiredArgsConstructor
public class PostLikePersistenceAdapter implements PostLikeRepository {

    private final PostLikeR2dbcRepository postLikeR2dbcRepository;
    private final PostLikeMapper postLikeMapper;

    @Override
    public Mono<PostLike> save(PostLike postLike) {
        return postLikeR2dbcRepository.save(postLikeMapper.toEntity(postLike))
                .map(postLikeMapper::toDomain);
    }

    @Override
    public Mono<PostLike> findByPostIdAndActorId(UUID postId, UUID actorId) {
        return postLikeR2dbcRepository.findByPostIdAndActorId(postId, actorId)
                .map(postLikeMapper::toDomain);
    }

    @Override
    public Mono<Void> deleteByPostIdAndActorId(UUID postId, UUID actorId) {
        return postLikeR2dbcRepository.deleteByPostIdAndActorId(postId, actorId);
    }

    @Override
    public Mono<Long> countByPostId(UUID postId) {
        return postLikeR2dbcRepository.countByPostId(postId);
    }

    @Override
    public Mono<Boolean> existsByPostIdAndActorId(UUID postId, UUID actorId) {
        return postLikeR2dbcRepository.existsByPostIdAndActorId(postId, actorId);
    }
}
