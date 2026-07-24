package com.businessbook.backend.domain.post.port.out;

import com.businessbook.backend.domain.post.model.Post;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Repository port for Post persistence.
 */
public interface PostRepository {

    Mono<Post> save(Post post);

    Mono<Post> findById(UUID id);

    Mono<Post> findBySlug(String slug);

    Flux<Post> findByOrganizationId(UUID organizationId, String status, int offset, int limit);

    Mono<Long> countByOrganizationId(UUID organizationId, String status);

    Mono<Void> deleteById(UUID id);

    Mono<Void> softDelete(UUID id);
}
