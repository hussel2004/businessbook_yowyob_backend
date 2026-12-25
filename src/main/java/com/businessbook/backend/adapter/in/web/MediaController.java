package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.MediaResponse;
import com.businessbook.backend.domain.media.model.Media;
import com.businessbook.backend.domain.media.port.in.MediaUseCase;
import com.businessbook.backend.domain.organization.model.Agency;
import com.businessbook.backend.domain.organization.port.in.AgencyUseCase;
import com.businessbook.backend.infrastructure.security.CurrentActor;
import com.businessbook.backend.infrastructure.security.OrganizationAccess;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for Media operations.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Media", description = "Media management operations")
public class MediaController {

        private final MediaUseCase mediaUseCase;
        private final CurrentActor currentActor;
        private final OrganizationAccess organizationAccess;
        private final AgencyUseCase agencyUseCase;

        private final com.businessbook.backend.infrastructure.storage.FileUploadService fileUploadService;

        @PostMapping(value = "/organizations/{organizationId}/media", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
        @ResponseStatus(HttpStatus.CREATED)
        @Operation(summary = "Upload media for an organization")
        public Mono<MediaResponse> uploadMedia(
                        @PathVariable UUID organizationId,
                        org.springframework.web.server.ServerWebExchange exchange) {

                return exchange.getMultipartData()
                                .flatMap(parts -> {
                                        java.util.Map<String, org.springframework.http.codec.multipart.Part> partMap = parts
                                                        .toSingleValueMap();
                                        org.springframework.http.codec.multipart.FilePart filePart = (org.springframework.http.codec.multipart.FilePart) partMap
                                                        .get("file");

                                        if (filePart == null) {
                                                return Mono.error(new IllegalArgumentException(
                                                                "File part is missing in request"));
                                        }

                                        org.springframework.http.codec.multipart.Part captionPart = partMap
                                                        .get("caption");
                                        org.springframework.http.codec.multipart.Part isCoverPart = partMap
                                                        .get("isCover");

                                        String caption = captionPart instanceof org.springframework.http.codec.multipart.FormFieldPart
                                                        ? ((org.springframework.http.codec.multipart.FormFieldPart) captionPart)
                                                                        .value()
                                                        : null;

                                        String isCoverStr = isCoverPart instanceof org.springframework.http.codec.multipart.FormFieldPart
                                                        ? ((org.springframework.http.codec.multipart.FormFieldPart) isCoverPart)
                                                                        .value()
                                                        : "false";

                                        Boolean isCover = Boolean.parseBoolean(isCoverStr);

                                        return currentActor.requireId()
                                                        .flatMap(actorId -> fileUploadService
                                                                        .storeImage(filePart, "organizations/"
                                                                                        + organizationId + "/media")
                                                                        .flatMap(url -> {
                                                                                Media media = Media.builder()
                                                                                                .mediableType(Media.MEDIABLE_ORGANIZATION)
                                                                                                .mediableId(organizationId)
                                                                                                .fileUrl(url)
                                                                                                .fileName(filePart
                                                                                                                .filename())
                                                                                                .fileType("IMAGE")
                                                                                                .mimeType(filePart
                                                                                                                .headers()
                                                                                                                .getContentType() != null
                                                                                                                                ? filePart.headers()
                                                                                                                                                .getContentType()
                                                                                                                                                .toString()
                                                                                                                                : "application/octet-stream")
                                                                                                .caption(caption)
                                                                                                .isCover(isCover)
                                                                                                .isPublic(true)
                                                                                                .uploadedBy(actorId)
                                                                                                .build();
                                                                                return mediaUseCase.uploadMedia(media);
                                                                        }));
                                })
                                .map(this::toResponse)
                                .doOnError(e -> org.slf4j.LoggerFactory.getLogger(MediaController.class)
                                                .error("Upload failed", e));
        }

        @GetMapping("/organizations/{organizationId}/gallery")
        @Operation(summary = "Get gallery for an organization")
        public Flux<MediaResponse> getOrganizationGallery(@PathVariable UUID organizationId) {
                return mediaUseCase.getMediaByOwner(Media.MEDIABLE_ORGANIZATION, organizationId)
                                .map(this::toResponse);
        }

        @GetMapping("/media/{id}")
        @Operation(summary = "Get media by ID")
        public Mono<MediaResponse> getMediaById(@PathVariable UUID id) {
                return mediaUseCase.getMediaById(id)
                                .map(this::toResponse);
        }

        @GetMapping("/media")
        @Operation(summary = "Get media by owner")
        public Flux<MediaResponse> getMediaByOwner(
                        @RequestParam String type,
                        @RequestParam UUID ownerId) {
                return mediaUseCase.getMediaByOwner(type, ownerId)
                                .map(this::toResponse);
        }

        @PutMapping("/media/{id}")
        @Operation(summary = "Update media metadata")
        public Mono<MediaResponse> updateMedia(
                        @PathVariable UUID id,
                        @RequestBody Media update) {
                return mediaUseCase.updateMedia(id, update)
                                .map(this::toResponse);
        }

        @PostMapping("/media/{id}/cover")
        @Operation(summary = "Set media as cover image")
        public Mono<MediaResponse> setCoverMedia(@PathVariable UUID id) {
                return mediaUseCase.setCoverMedia(id)
                                .map(this::toResponse);
        }

        @PostMapping("/media/reorder")
        @Operation(summary = "Reorder media items")
        public Mono<Void> reorderMedia(
                        @RequestParam String type,
                        @RequestParam UUID ownerId,
                        @RequestBody List<UUID> orderedIds) {
                // L'entreprise n'est pas dans l'URL : la garde centrale ne peut pas la vérifier.
                Mono<UUID> entreprise = "agency".equalsIgnoreCase(type)
                                ? agencyUseCase.getAgencyById(ownerId).map(Agency::getOrganizationId)
                                : Mono.just(ownerId);
                return entreprise.flatMap(id -> organizationAccess.exiger(id, OrganizationAccess.Droit.EDITER))
                                .then(mediaUseCase.reorderMedia(type, ownerId, orderedIds));
        }

        @DeleteMapping("/media/{id}")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Operation(summary = "Delete media")
        public Mono<Void> deleteMedia(@PathVariable UUID id) {
                return mediaUseCase.deleteMedia(id);
        }

        private MediaResponse toResponse(Media media) {
                return MediaResponse.builder()
                                .id(media.getId())
                                .mediableType(media.getMediableType())
                                .mediableId(media.getMediableId())
                                .fileUrl(media.getFileUrl())
                                .fileName(media.getFileName())
                                .fileType(media.getFileType())
                                .mimeType(media.getMimeType())
                                .fileSizeBytes(media.getFileSizeBytes())
                                .thumbnailUrl(media.getThumbnailUrl())
                                .mediumUrl(media.getMediumUrl())
                                .altText(media.getAltText())
                                .caption(media.getCaption())
                                .width(media.getWidth())
                                .height(media.getHeight())
                                .durationSeconds(media.getDurationSeconds())
                                .displayOrder(media.getDisplayOrder())
                                .isCover(media.getIsCover())
                                .isPublic(media.getIsPublic())
                                .createdAt(media.getCreatedAt())
                                .build();
        }
}
