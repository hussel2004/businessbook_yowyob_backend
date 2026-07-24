package com.businessbook.backend.domain.media.port.in;

import com.businessbook.backend.domain.media.model.Media;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Use case interface for Media operations.
 */
public interface MediaUseCase {

    Mono<Media> uploadMedia(Media media);

    Mono<Media> getMediaById(UUID id);

    Flux<Media> getMediaByOwner(String mediableType, UUID mediableId);

    Mono<Media> updateMedia(UUID id, Media media);

    Mono<Media> setCoverMedia(UUID id);

    Mono<Void> deleteMedia(UUID id);

    Mono<Long> countByOwner(String mediableType, UUID mediableId);

    /**
     * Reorder media items for a given owner.
     */
    Mono<Void> reorderMedia(String mediableType, UUID mediableId, java.util.List<UUID> orderedIds);
}
