package com.businessbook.backend.infrastructure.kernel;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Stockage de fichiers via le service "files" de kernel-core (MinIO en interne).
 * Auth par X-Client-Id/X-Api-Key uniquement — pas de credentials S3 côté BusinessBook.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KernelFileStorageService {

    @Qualifier("kernelClient")
    private final WebClient kernelClient;

    public Mono<UUID> uploadFile(FilePart filePart, String documentType) {
        org.springframework.http.client.MultipartBodyBuilder builder = new org.springframework.http.client.MultipartBodyBuilder();
        builder.asyncPart("file", filePart.content(), DataBuffer.class)
                .filename(filePart.filename())
                .contentType(filePart.headers().getContentType() != null
                        ? filePart.headers().getContentType()
                        : MediaType.APPLICATION_OCTET_STREAM);

        return kernelClient.post()
                .uri(uriBuilder -> uriBuilder.path("/api/files")
                        .queryParam("documentType", documentType)
                        .build())
                .body(BodyInserters.fromMultipartData(builder.build()))
                .retrieve()
                .bodyToMono(StoredFileWrapper.class)
                .map(w -> UUID.fromString(w.data().id()))
                .doOnSuccess(id -> log.info("File stored on kernel-core: {}", id))
                .doOnError(e -> log.error("Failed to store file on kernel-core", e));
    }

    /**
     * Proxifie la lecture d'un fichier kernel-core (l'endpoint kernel exige
     * X-Client-Id/X-Api-Key, que le navigateur ne peut pas fournir directement).
     */
    public Mono<ResponseEntity<Flux<DataBuffer>>> fetchFileContent(UUID fileId) {
        return kernelClient.get()
                .uri("/api/files/{id}/content", fileId)
                .exchangeToMono(response -> {
                    HttpHeaders headers = new HttpHeaders();
                    MediaType contentType = response.headers().contentType().orElse(MediaType.APPLICATION_OCTET_STREAM);
                    headers.setContentType(contentType);
                    headers.setCacheControl("public, max-age=86400");
                    return Mono.just(ResponseEntity.status(response.statusCode())
                            .headers(headers)
                            .body(response.bodyToFlux(DataBuffer.class)));
                });
    }

    private record StoredFileWrapper(boolean success, StoredFileData data) {}
    private record StoredFileData(String id) {}
}
