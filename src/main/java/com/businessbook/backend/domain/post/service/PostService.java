package com.businessbook.backend.domain.post.service;

import com.businessbook.backend.domain.post.model.Post;
import com.businessbook.backend.domain.post.model.PostLike;
import com.businessbook.backend.domain.post.port.in.PostUseCase;
import com.businessbook.backend.domain.post.port.out.PostLikeRepository;
import com.businessbook.backend.domain.post.port.out.PostRepository;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * Service implementation for Post operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PostService implements PostUseCase {

    private final PostRepository postRepository;
    private final PostLikeRepository postLikeRepository;

    @Override
    public Mono<Post> createPost(Post post) {
        log.info("Creating post for organization: {}", post.getOrganizationId());
        post.setId(UUID.randomUUID());
        post.setCreatedAt(Instant.now());
        post.setStatus(Post.STATUS_DRAFT);
        post.setViewsCount(0);
        post.setLikesCount(0);
        post.setCommentsCount(0);
        post.setSharesCount(0);
        post.setIsPinned(false);
        post.setIsFeatured(false);
        post.setExcerpt(textOrNull(post.getExcerpt()));
        post.setCoverImageUrl(textOrNull(post.getCoverImageUrl()));

        if (post.getSlug() == null || post.getSlug().isBlank()) {
            post.setSlug(generateSlug(post.getTitle()));
        }

        return postRepository.save(post);
    }

    @Override
    public Mono<Post> updatePost(UUID id, Post update) {
        return postRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Post not found: " + id)))
                .flatMap(existing -> {
                    if (update.getTitle() != null)
                        existing.setTitle(update.getTitle());
                    if (update.getContent() != null)
                        existing.setContent(update.getContent());
                    // Un texte vide efface le résumé ou l'image ; un champ absent ne change rien
                    if (update.getExcerpt() != null)
                        existing.setExcerpt(textOrNull(update.getExcerpt()));
                    if (update.getCoverImageUrl() != null)
                        existing.setCoverImageUrl(textOrNull(update.getCoverImageUrl()));
                    if (update.getPostType() != null)
                        existing.setPostType(update.getPostType());
                    if (update.getIsPinned() != null)
                        existing.setIsPinned(update.getIsPinned());
                    existing.setUpdatedAt(Instant.now());
                    return postRepository.save(existing);
                });
    }

    @Override
    public Mono<Post> getPostById(UUID id) {
        return postRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Post not found: " + id)));
    }

    @Override
    public Mono<Post> getPostBySlug(String slug) {
        return postRepository.findBySlug(slug)
                .switchIfEmpty(Mono.error(new NotFoundException("Post not found: " + slug)));
    }

    @Override
    public Flux<Post> getPostsByOrganization(UUID organizationId, String status, int page, int size) {
        int offset = page * size;
        return postRepository.findByOrganizationId(organizationId, status, offset, size);
    }

    @Override
    public Mono<Long> countPostsByOrganization(UUID organizationId, String status) {
        return postRepository.countByOrganizationId(organizationId, status);
    }

    @Override
    public Mono<Post> publishPost(UUID id) {
        return postRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Post not found: " + id)))
                .flatMap(post -> {
                    post.setStatus(Post.STATUS_PUBLISHED);
                    // Remettre en ligne un article archivé ne le fait pas passer pour nouveau
                    if (post.getPublishedAt() == null) {
                        post.setPublishedAt(Instant.now());
                    }
                    post.setUpdatedAt(Instant.now());
                    return postRepository.save(post);
                });
    }

    @Override
    public Mono<Post> archivePost(UUID id) {
        return postRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Post not found: " + id)))
                .flatMap(post -> {
                    post.setStatus(Post.STATUS_ARCHIVED);
                    post.setUpdatedAt(Instant.now());
                    return postRepository.save(post);
                });
    }

    @Override
    public Mono<Void> deletePost(UUID id) {
        return postRepository.softDelete(id);
    }

    @Override
    public Mono<Boolean> likePost(UUID postId, UUID actorId) {
        return postLikeRepository.existsByPostIdAndActorId(postId, actorId)
                .flatMap(exists -> {
                    if (exists) {
                        return Mono.just(false); // Already liked
                    }
                    PostLike like = PostLike.builder()
                            .id(UUID.randomUUID())
                            .postId(postId)
                            .actorId(actorId)
                            .createdAt(Instant.now())
                            .build();
                    return postLikeRepository.save(like)
                            .then(updateLikesCount(postId, 1))
                            .thenReturn(true);
                });
    }

    @Override
    public Mono<Boolean> unlikePost(UUID postId, UUID actorId) {
        return postLikeRepository.existsByPostIdAndActorId(postId, actorId)
                .flatMap(exists -> {
                    if (!exists) {
                        return Mono.just(false); // Not liked
                    }
                    return postLikeRepository.deleteByPostIdAndActorId(postId, actorId)
                            .then(updateLikesCount(postId, -1))
                            .thenReturn(true);
                });
    }

    @Override
    public Mono<Boolean> hasLiked(UUID postId, UUID actorId) {
        return postLikeRepository.existsByPostIdAndActorId(postId, actorId);
    }

    @Override
    public Mono<Long> getLikesCount(UUID postId) {
        return postLikeRepository.countByPostId(postId);
    }

    private Mono<Void> updateLikesCount(UUID postId, int delta) {
        return postRepository.findById(postId)
                .flatMap(post -> {
                    post.setLikesCount(Math.max(0, post.getLikesCount() + delta));
                    return postRepository.save(post);
                })
                .then();
    }

    private String generateSlug(String title) {
        if (title == null)
            return UUID.randomUUID().toString().substring(0, 8);
        return title.toLowerCase()
                .replaceAll("[^a-z0-9\\s-]", "")
                .replaceAll("\\s+", "-")
                .replaceAll("-+", "-")
                .replaceFirst("^-", "")
                .replaceFirst("-$", "")
                + "-" + UUID.randomUUID().toString().substring(0, 6);
    }

    private static String textOrNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }
}
