package com.businessbook.backend.adapter.out.persistence.post;

import com.businessbook.backend.domain.post.model.Post;
import com.businessbook.backend.domain.post.port.out.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Persistence adapter implementing PostRepository port.
 */
@Component
@RequiredArgsConstructor
public class PostPersistenceAdapter implements PostRepository {

    private final PostR2dbcRepository postR2dbcRepository;
    private final PostMapper postMapper;

    @Override
    public Mono<Post> save(Post post) {
        PostEntity entity = postMapper.toEntity(post);

        // If ID is null, this is a new entity
        if (post.getId() == null) {
            entity.setNewEntity(true);
            return postR2dbcRepository.save(entity)
                    .map(postMapper::toDomain);
        }

        // Check if entity exists to determine INSERT vs UPDATE
        return postR2dbcRepository.existsById(post.getId())
                .flatMap(exists -> {
                    entity.setNewEntity(!exists);
                    return postR2dbcRepository.save(entity);
                })
                .map(postMapper::toDomain);
    }

    @Override
    public Mono<Post> findById(UUID id) {
        return postR2dbcRepository.findById(id)
                .map(postMapper::toDomain);
    }

    @Override
    public Mono<Post> findBySlug(String slug) {
        return postR2dbcRepository.findBySlug(slug)
                .map(postMapper::toDomain);
    }

    @Override
    public Flux<Post> findByOrganizationId(UUID organizationId, String status, int offset, int limit) {
        return postR2dbcRepository.findByOrganizationId(organizationId, status, offset, limit)
                .map(postMapper::toDomain);
    }

    @Override
    public Mono<Long> countByOrganizationId(UUID organizationId, String status) {
        return postR2dbcRepository.countByOrganizationId(organizationId, status);
    }

    @Override
    public Mono<Void> deleteById(UUID id) {
        return postR2dbcRepository.deleteById(id);
    }

    @Override
    public Mono<Void> softDelete(UUID id) {
        return postR2dbcRepository.softDelete(id);
    }
}
