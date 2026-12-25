package com.businessbook.backend.domain.media.service;

import com.businessbook.backend.domain.media.model.Media;
import com.businessbook.backend.domain.media.port.in.MediaUseCase;
import com.businessbook.backend.domain.media.port.out.MediaRepository;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Service implementation for Media operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MediaService implements MediaUseCase {

    private final MediaRepository mediaRepository;

    @Override
    public Mono<Media> uploadMedia(Media media) {
        log.info("Uploading media for {}: {}", media.getMediableType(), media.getMediableId());
        media.setId(UUID.randomUUID());
        media.setCreatedAt(Instant.now());

        if (media.getIsCover() == null) {
            media.setIsCover(false);
        }
        if (media.getIsPublic() == null) {
            media.setIsPublic(true);
        }

        return Mono.justOrEmpty(media.getDisplayOrder())
                .switchIfEmpty(Mono.defer(() -> mediaRepository.nextDisplayOrder(media.getMediableType(), media.getMediableId())))
                .flatMap(rang -> {
                    media.setDisplayOrder(rang);
                    return mediaRepository.create(media);
                });
    }

    @Override
    public Mono<Media> getMediaById(UUID id) {
        return mediaRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Media not found: " + id)));
    }

    @Override
    public Flux<Media> getMediaByOwner(String mediableType, UUID mediableId) {
        return mediaRepository.findByMediableTypeAndMediableId(mediableType, mediableId);
    }

    @Override
    public Mono<Media> updateMedia(UUID id, Media update) {
        return mediaRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Media not found: " + id)))
                .flatMap(existing -> {
                    if (update.getAltText() != null)
                        existing.setAltText(update.getAltText());
                    if (update.getCaption() != null)
                        existing.setCaption(update.getCaption());
                    if (update.getDisplayOrder() != null)
                        existing.setDisplayOrder(update.getDisplayOrder());
                    if (update.getIsPublic() != null)
                        existing.setIsPublic(update.getIsPublic());
                    return mediaRepository.save(existing);
                });
    }

    @Override
    public Mono<Media> setCoverMedia(UUID id) {
        return mediaRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("Media not found: " + id)))
                .flatMap(media -> {
                    // Clear existing cover flag for same owner
                    return mediaRepository.clearCoverFlag(media.getMediableType(), media.getMediableId())
                            .then(Mono.defer(() -> {
                                media.setIsCover(true);
                                return mediaRepository.save(media);
                            }));
                });
    }

    @Override
    public Mono<Void> deleteMedia(UUID id) {
        return mediaRepository.softDelete(id);
    }

    @Override
    public Mono<Long> countByOwner(String mediableType, UUID mediableId) {
        return mediaRepository.countByMediableTypeAndMediableId(mediableType, mediableId);
    }

    @Override
    public Mono<Void> reorderMedia(String mediableType, UUID mediableId, List<UUID> orderedIds) {
        return Flux.fromIterable(orderedIds)
                .index()
                .flatMap(tuple -> {
                    int order = tuple.getT1().intValue();
                    UUID mediaId = tuple.getT2();
                    return mediaRepository.updateDisplayOrder(mediaId, mediableType, mediableId, order);
                })
                .then();
    }
}
