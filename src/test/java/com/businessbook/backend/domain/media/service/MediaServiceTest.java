package com.businessbook.backend.domain.media.service;

import com.businessbook.backend.domain.media.model.Media;
import com.businessbook.backend.domain.media.port.out.MediaRepository;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MediaServiceTest {

    @Mock
    private MediaRepository mediaRepository;

    private MediaService mediaService;

    @BeforeEach
    void setUp() {
        mediaService = new MediaService(mediaRepository);
    }

    @Test
    void uploadMedia_shouldSave() {
        Media media = Media.builder()
                .mediableType("ORGANIZATION")
                .mediableId(UUID.randomUUID())
                .fileName("test.jpg")
                .build();

        when(mediaRepository.nextDisplayOrder("ORGANIZATION", media.getMediableId())).thenReturn(Mono.just(3));
        when(mediaRepository.create(any(Media.class))).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(mediaService.uploadMedia(media))
                .expectNextMatches(saved -> saved.getId() != null && saved.getCreatedAt() != null && saved.getDisplayOrder() == 3)
                .verifyComplete();
    }

    @Test
    void getMediaById_shouldReturnMedia() {
        UUID id = UUID.randomUUID();
        Media media = Media.builder().id(id).build();

        when(mediaRepository.findById(id)).thenReturn(Mono.just(media));

        StepVerifier.create(mediaService.getMediaById(id))
                .expectNext(media)
                .verifyComplete();
    }

    @Test
    void getMediaById_shouldThrowNotFound() {
        UUID id = UUID.randomUUID();
        when(mediaRepository.findById(id)).thenReturn(Mono.empty());

        StepVerifier.create(mediaService.getMediaById(id))
                .expectError(NotFoundException.class)
                .verify();
    }

    @Test
    void getMediaByOwner_shouldReturnFlux() {
        UUID ownerId = UUID.randomUUID();
        Media m1 = Media.builder().id(UUID.randomUUID()).build();
        when(mediaRepository.findByMediableTypeAndMediableId("ORGANIZATION", ownerId))
                .thenReturn(Flux.just(m1));

        StepVerifier.create(mediaService.getMediaByOwner("ORGANIZATION", ownerId))
                .expectNext(m1)
                .verifyComplete();
    }

    @Test
    void updateMedia_shouldUpdateAndSave() {
        UUID id = UUID.randomUUID();
        Media existing = Media.builder().id(id).caption("Old").build();
        Media update = Media.builder().caption("New").build();

        when(mediaRepository.findById(id)).thenReturn(Mono.just(existing));
        when(mediaRepository.save(any(Media.class))).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(mediaService.updateMedia(id, update))
                .expectNextMatches(saved -> "New".equals(saved.getCaption()))
                .verifyComplete();
    }

    @Test
    void setCoverMedia_shouldClearAndSet() {
        UUID id = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        Media media = Media.builder().id(id).mediableType("ORGANIZATION").mediableId(ownerId).isCover(false).build();

        when(mediaRepository.findById(id)).thenReturn(Mono.just(media));
        when(mediaRepository.clearCoverFlag("ORGANIZATION", ownerId)).thenReturn(Mono.empty());
        when(mediaRepository.save(any(Media.class))).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(mediaService.setCoverMedia(id))
                .expectNextMatches(saved -> saved.getIsCover())
                .verifyComplete();

        verify(mediaRepository).clearCoverFlag("ORGANIZATION", ownerId);
    }

    @Test
    void deleteMedia_shouldSoftDelete() {
        UUID id = UUID.randomUUID();
        when(mediaRepository.softDelete(id)).thenReturn(Mono.empty());

        StepVerifier.create(mediaService.deleteMedia(id))
                .verifyComplete();
    }
}
