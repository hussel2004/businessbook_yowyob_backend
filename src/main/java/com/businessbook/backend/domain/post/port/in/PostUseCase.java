package com.businessbook.backend.domain.post.port.in;

import com.businessbook.backend.domain.post.model.Post;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Use case interface for Post operations.
 */
public interface PostUseCase {

    Mono<Post> createPost(Post post);

    Mono<Post> updatePost(UUID id, Post post);

    Mono<Post> getPostById(UUID id);

    Mono<Post> getPostBySlug(String slug);

    Flux<Post> getPostsByOrganization(UUID organizationId, String status, int page, int size);

    Mono<Long> countPostsByOrganization(UUID organizationId, String status);

    Mono<Post> publishPost(UUID id);

    Mono<Post> archivePost(UUID id);

    Mono<Void> deletePost(UUID id);

    Mono<Boolean> likePost(UUID postId, UUID actorId);

    Mono<Boolean> unlikePost(UUID postId, UUID actorId);

    Mono<Boolean> hasLiked(UUID postId, UUID actorId);

    Mono<Long> getLikesCount(UUID postId);
}
