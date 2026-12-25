package com.businessbook.backend.adapter.out.persistence.media;

import com.businessbook.backend.domain.media.model.Media;
import com.businessbook.backend.domain.media.port.out.MediaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Persistence adapter implementing MediaRepository port.
 */
@Component
@RequiredArgsConstructor
public class MediaPersistenceAdapter implements MediaRepository {

    private final MediaR2dbcRepository mediaR2dbcRepository;
    private final MediaMapper mediaMapper;

    @Override
    public Mono<Media> create(Media media) {
        MediaEntity entity = mediaMapper.toEntity(media);
        entity.setNewRecord(true);
        return mediaR2dbcRepository.save(entity)
                .map(mediaMapper::toDomain);
    }

    @Override
    public Mono<Media> save(Media media) {
        return mediaR2dbcRepository.save(mediaMapper.toEntity(media))
                .map(mediaMapper::toDomain);
    }

    @Override
    public Mono<Media> findById(UUID id) {
        return mediaR2dbcRepository.findById(id)
                .map(mediaMapper::toDomain);
    }

    @Override
    public Flux<Media> findByMediableTypeAndMediableId(String mediableType, UUID mediableId) {
        return mediaR2dbcRepository.findByMediableTypeAndMediableId(mediableType, mediableId)
                .map(mediaMapper::toDomain);
    }

    @Override
    public Mono<Long> countByMediableTypeAndMediableId(String mediableType, UUID mediableId) {
        return mediaR2dbcRepository.countByMediableTypeAndMediableId(mediableType, mediableId);
    }

    @Override
    public Mono<Void> deleteById(UUID id) {
        return mediaR2dbcRepository.deleteById(id);
    }

    @Override
    public Mono<Void> softDelete(UUID id) {
        return mediaR2dbcRepository.softDelete(id);
    }

    @Override
    public Mono<Void> clearCoverFlag(String mediableType, UUID mediableId) {
        return mediaR2dbcRepository.clearCoverFlag(mediableType, mediableId);
    }

    @Override
    public Mono<Void> updateDisplayOrder(UUID id, String mediableType, UUID mediableId, int displayOrder) {
        return mediaR2dbcRepository.updateDisplayOrder(id, mediableType, mediableId, displayOrder);
    }

    @Override
    public Mono<Integer> nextDisplayOrder(String mediableType, UUID mediableId) {
        return mediaR2dbcRepository.nextDisplayOrder(mediableType, mediableId);
    }
}
