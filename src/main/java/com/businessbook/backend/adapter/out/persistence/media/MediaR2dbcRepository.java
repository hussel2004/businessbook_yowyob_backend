package com.businessbook.backend.adapter.out.persistence.media;

import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for Media entities.
 */
@Repository
public interface MediaR2dbcRepository extends R2dbcRepository<MediaEntity, UUID> {

    @Query("SELECT * FROM media WHERE mediable_type = :mediableType AND mediable_id = :mediableId " +
            "AND deleted_at IS NULL ORDER BY display_order, created_at")
    Flux<MediaEntity> findByMediableTypeAndMediableId(String mediableType, UUID mediableId);

    @Query("SELECT COUNT(*) FROM media WHERE mediable_type = :mediableType AND mediable_id = :mediableId " +
            "AND deleted_at IS NULL")
    Mono<Long> countByMediableTypeAndMediableId(String mediableType, UUID mediableId);

    @Modifying
    @Query("UPDATE media SET deleted_at = NOW() WHERE id = :id")
    Mono<Void> softDelete(UUID id);

    @Modifying
    @Query("UPDATE media SET is_cover = false WHERE mediable_type = :mediableType AND mediable_id = :mediableId")
    Mono<Void> clearCoverFlag(String mediableType, UUID mediableId);

    @Modifying
    @Query("UPDATE media SET display_order = :displayOrder WHERE id = :id AND mediable_type = :mediableType " +
            "AND mediable_id = :mediableId")
    Mono<Void> updateDisplayOrder(UUID id, String mediableType, UUID mediableId, int displayOrder);

    @Query("SELECT COALESCE(MAX(display_order), -1) + 1 FROM media WHERE mediable_type = :mediableType " +
            "AND mediable_id = :mediableId AND deleted_at IS NULL")
    Mono<Integer> nextDisplayOrder(String mediableType, UUID mediableId);
}
