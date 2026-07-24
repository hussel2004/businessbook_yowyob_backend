package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.CreatePostRequest;
import com.businessbook.backend.adapter.in.web.dto.PageResponse;
import com.businessbook.backend.adapter.in.web.dto.PostResponse;
import com.businessbook.backend.adapter.in.web.dto.UpdatePostRequest;
import com.businessbook.backend.domain.post.model.Post;
import com.businessbook.backend.domain.post.port.in.PostUseCase;
import com.businessbook.backend.infrastructure.security.SecurityContextUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * REST controller for Post operations.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Posts", description = "Post management operations")
public class PostController {

        private final PostUseCase postUseCase;

        @PostMapping("/organizations/{organizationId}/posts")
        @ResponseStatus(HttpStatus.CREATED)
        @PreAuthorize("isAuthenticated()")
        @Operation(summary = "Create a new post")
        public Mono<PostResponse> createPost(
                        @PathVariable UUID organizationId,
                        @Valid @RequestBody CreatePostRequest request) {
                // Note: authorId is set to null because the JWT contains user ID, not actor ID
                // The proper fix would be to look up the actor associated with the user
                Post post = Post.builder()
                                .organizationId(organizationId)
                                .authorId(null) // Temporarily null to avoid FK constraint violation
                                .postType(request.getPostType())
                                .title(request.getTitle())
                                .content(request.getContent())
                                .excerpt(request.getExcerpt())
                                .coverImageUrl(request.getCoverImageUrl())
                                .mediaIds(request.getMediaIds())
                                .build();
                return postUseCase.createPost(post)
                                .map(this::toResponse);
        }

        @GetMapping("/organizations/{organizationId}/posts")
        @Operation(summary = "List posts by organization")
        public Mono<PageResponse<PostResponse>> getPostsByOrganization(
                        @PathVariable UUID organizationId,
                        @RequestParam(required = false) String status,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size) {
                return Mono.zip(
                                postUseCase.getPostsByOrganization(organizationId, status, page, size)
                                                .map(this::toResponse)
                                                .collectList(),
                                postUseCase.countPostsByOrganization(organizationId, status))
                                .map(tuple -> new PageResponse<>(
                                                tuple.getT1(),
                                                page,
                                                size,
                                                tuple.getT2(),
                                                (int) Math.ceil((double) tuple.getT2() / size)));
        }

        @GetMapping("/posts/{id}")
        @Operation(summary = "Get a post by ID")
        public Mono<PostResponse> getPostById(@PathVariable UUID id) {
                return postUseCase.getPostById(id)
                                .flatMap(post -> SecurityContextUtils.getActorId()
                                                .flatMap(actorId -> postUseCase.hasLiked(id, actorId)
                                                                .map(hasLiked -> toResponse(post, hasLiked)))
                                                .switchIfEmpty(Mono.just(toResponse(post))));
        }

        @GetMapping("/posts/slug/{slug}")
        @Operation(summary = "Get a post by slug")
        public Mono<PostResponse> getPostBySlug(@PathVariable String slug) {
                return postUseCase.getPostBySlug(slug)
                                .map(this::toResponse);
        }

        @PutMapping("/posts/{id}")
        @Operation(summary = "Update a post")
        public Mono<PostResponse> updatePost(
                        @PathVariable UUID id,
                        @Valid @RequestBody UpdatePostRequest request) {
                Post update = Post.builder()
                                .postType(request.getPostType())
                                .title(request.getTitle())
                                .content(request.getContent())
                                .excerpt(request.getExcerpt())
                                .coverImageUrl(request.getCoverImageUrl())
                                .isPinned(request.getIsPinned())
                                .isFeatured(request.getIsFeatured())
                                .build();
                return postUseCase.updatePost(id, update)
                                .map(this::toResponse);
        }

        @PostMapping("/posts/{id}/publish")
        @Operation(summary = "Publish a post")
        public Mono<PostResponse> publishPost(@PathVariable UUID id) {
                return postUseCase.publishPost(id)
                                .map(this::toResponse);
        }

        @PostMapping("/posts/{id}/archive")
        @Operation(summary = "Archive a post")
        public Mono<PostResponse> archivePost(@PathVariable UUID id) {
                return postUseCase.archivePost(id)
                                .map(this::toResponse);
        }

        @DeleteMapping("/posts/{id}")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Operation(summary = "Delete a post")
        public Mono<Void> deletePost(@PathVariable UUID id) {
                return postUseCase.deletePost(id);
        }

        @PostMapping("/posts/{id}/like")
        @Operation(summary = "Like a post")
        public Mono<Boolean> likePost(@PathVariable UUID id) {
                return SecurityContextUtils.getActorId()
                                .flatMap(actorId -> postUseCase.likePost(id, actorId));
        }

        @DeleteMapping("/posts/{id}/like")
        @Operation(summary = "Unlike a post")
        public Mono<Boolean> unlikePost(@PathVariable UUID id) {
                return SecurityContextUtils.getActorId()
                                .flatMap(actorId -> postUseCase.unlikePost(id, actorId));
        }

        private PostResponse toResponse(Post post) {
                return toResponse(post, null);
        }

        private PostResponse toResponse(Post post, Boolean hasLiked) {
                return PostResponse.builder()
                                .id(post.getId())
                                .organizationId(post.getOrganizationId())
                                .authorId(post.getAuthorId())
                                .postType(post.getPostType())
                                .title(post.getTitle())
                                .slug(post.getSlug())
                                .content(post.getContent())
                                .excerpt(post.getExcerpt())
                                .coverImageUrl(post.getCoverImageUrl())
                                .status(post.getStatus())
                                .publishedAt(post.getPublishedAt())
                                .isPinned(post.getIsPinned())
                                .isFeatured(post.getIsFeatured())
                                .viewsCount(post.getViewsCount())
                                .likesCount(post.getLikesCount())
                                .commentsCount(post.getCommentsCount())
                                .sharesCount(post.getSharesCount())
                                .createdAt(post.getCreatedAt())
                                .updatedAt(post.getUpdatedAt())
                                .hasLiked(hasLiked)
                                .build();
        }
}
