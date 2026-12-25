package com.businessbook.backend.adapter.out.persistence.post;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for Post entities.
 */
@Repository
public interface PostR2dbcRepository extends R2dbcRepository<PostEntity, UUID> {

    Mono<PostEntity> findBySlug(String slug);

    @Query("SELECT * FROM post WHERE organization_id = :organizationId AND deleted_at IS NULL " +
            "AND (:status IS NULL OR status = :status) ORDER BY COALESCE(published_at, created_at) DESC LIMIT :limit OFFSET :offset")
    Flux<PostEntity> findByOrganizationId(UUID organizationId, String status, int offset, int limit);

    @Query("SELECT COUNT(*) FROM post WHERE organization_id = :organizationId AND deleted_at IS NULL " +
            "AND (:status IS NULL OR status = :status)")
    Mono<Long> countByOrganizationId(UUID organizationId, String status);

    @Query("UPDATE post SET deleted_at = NOW() WHERE id = :id")
    Mono<Void> softDelete(UUID id);
}
