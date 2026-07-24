package com.businessbook.backend.domain.post.service;

import com.businessbook.backend.domain.post.model.Post;
import com.businessbook.backend.domain.post.port.out.PostLikeRepository;
import com.businessbook.backend.domain.post.port.out.PostRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PostServiceTest {

    @Mock
    private PostRepository postRepository;

    @Mock
    private PostLikeRepository postLikeRepository;

    @InjectMocks
    private PostService postService;

    @Nested
    @DisplayName("createPost")
    class CreatePost {
        @Test
        @DisplayName("Should create post with slug generation")
        void create_success() {
            when(postRepository.save(any(Post.class)))
                    .thenAnswer(i -> Mono.just(i.getArgument(0)));

            Post input = Post.builder()
                    .organizationId(UUID.randomUUID())
                    .title("Hello World Post")
                    .content("Content")
                    .build();

            StepVerifier.create(postService.createPost(input))
                    .expectNextMatches(p -> p.getSlug().startsWith("hello-world-post") &&
                            p.getStatus().equals(Post.STATUS_DRAFT) &&
                            p.getViewsCount() == 0)
                    .verifyComplete();
        }
    }

    @Nested
    @DisplayName("publishPost")
    class PublishPost {
        @Test
        @DisplayName("Should publish post")
        void publish_success() {
            UUID id = UUID.randomUUID();
            Post existing = Post.builder().id(id).status(Post.STATUS_DRAFT).build();

            when(postRepository.findById(id)).thenReturn(Mono.just(existing));
            when(postRepository.save(any(Post.class))).thenAnswer(i -> Mono.just(i.getArgument(0)));

            StepVerifier.create(postService.publishPost(id))
                    .expectNextMatches(p -> p.getStatus().equals(Post.STATUS_PUBLISHED) &&
                            p.getPublishedAt() != null)
                    .verifyComplete();
        }
    }
}
