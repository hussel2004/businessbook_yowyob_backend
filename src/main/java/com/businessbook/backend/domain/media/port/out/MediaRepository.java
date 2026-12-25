package com.businessbook.backend.domain.media.port.out;

import com.businessbook.backend.domain.media.model.Media;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Repository port for Media persistence.
 */
public interface MediaRepository {

    Mono<Media> create(Media media);

    Mono<Media> save(Media media);

    Mono<Media> findById(UUID id);

    Flux<Media> findByMediableTypeAndMediableId(String mediableType, UUID mediableId);

    Mono<Long> countByMediableTypeAndMediableId(String mediableType, UUID mediableId);

    Mono<Void> deleteById(UUID id);

    Mono<Void> softDelete(UUID id);

    Mono<Void> clearCoverFlag(String mediableType, UUID mediableId);

    /** Sans effet si le média n'appartient pas à ce propriétaire. */
    Mono<Void> updateDisplayOrder(UUID id, String mediableType, UUID mediableId, int displayOrder);

    /** Rang qui place un média après tous les autres. */
    Mono<Integer> nextDisplayOrder(String mediableType, UUID mediableId);
}
