package com.businessbook.backend.infrastructure.kernel;

import com.businessbook.backend.infrastructure.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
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

        return doUpload(builder, documentType);
    }

    /**
     * Variante envoyant un fichier déjà présent sur disque. Utilisée quand une copie locale est
     * écrite d'abord (cache de lecture) : le contenu d'un {@link FilePart} ne pouvant être consommé
     * qu'une seule fois, l'upload kernel repart du fichier local.
     */
    public Mono<UUID> uploadFile(java.nio.file.Path path, String filename, MediaType contentType, String documentType) {
        org.springframework.http.client.MultipartBodyBuilder builder = new org.springframework.http.client.MultipartBodyBuilder();
        builder.part("file", new org.springframework.core.io.FileSystemResource(path))
                .filename(filename)
                .contentType(contentType != null ? contentType : MediaType.APPLICATION_OCTET_STREAM);

        return doUpload(builder, documentType);
    }

    private Mono<UUID> doUpload(org.springframework.http.client.MultipartBodyBuilder builder, String documentType) {
        return userJwt().flatMap(jwt -> kernelClient.post()
                .uri(uriBuilder -> uriBuilder.path("/api/files")
                        .queryParam("documentType", documentType)
                        .build())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt)
                .body(BodyInserters.fromMultipartData(builder.build()))
                .retrieve()
                .bodyToMono(StoredFileWrapper.class)
                .map(w -> UUID.fromString(w.data().id()))
                .doOnSuccess(id -> log.info("File stored on kernel-core: {}", id))
                .doOnError(e -> log.error("Failed to store file on kernel-core", e)));
    }

    // FileController (kernel-core) exige un contexte utilisateur
    // (@PreAuthorize hasUserContext) — X-Client-Id/X-Api-Key seuls ne suffisent pas pour /api/files.
    private Mono<String> userJwt() {
        return optionalUserJwt()
                .switchIfEmpty(Mono.error(new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "No user session available for kernel file upload")));
    }

    private Mono<String> optionalUserJwt() {
        return ReactiveSecurityContextHolder.getContext()
                .map(ctx -> ctx.getAuthentication().getPrincipal())
                .cast(AuthenticatedUser.class)
                .map(AuthenticatedUser::getRawToken)
                .filter(jwt -> jwt != null && !jwt.isBlank());
    }

    /**
     * Proxifie la lecture d'un fichier kernel-core. Utilise GET /api/files/{id} (lecture normale,
     * PAS /api/files/{id}/content réservé aux ClientApplications KYC comme VerifID). Le kernel exige
     * un contexte utilisateur réel (tenantId+userId) même pour la lecture — pas de mode "fichier
     * public" côté kernel (service pensé pour des documents privés, pas un CDN d'assets publics).
     * Sans session BusinessBook (visiteur anonyme), le kernel renverra 401/403 — c'est attendu tant
     * que Cloudinary (chemin normal pour les images publiques) n'est pas configuré.
     */
    public Mono<ResponseEntity<Flux<DataBuffer>>> fetchFileContent(UUID fileId) {
        return optionalUserJwt()
                .defaultIfEmpty("")
                .flatMap(jwt -> {
                    WebClient.RequestHeadersSpec<?> request = kernelClient.get().uri("/api/files/{id}", fileId);
                    if (!jwt.isBlank()) {
                        request = request.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt);
                    }
                    return request.exchangeToMono(response -> {
                        if (!response.statusCode().is2xxSuccessful()) {
                            return response.bodyToMono(String.class)
                                    .defaultIfEmpty("")
                                    .doOnNext(body -> log.warn("Kernel file read failed for {} -> {} : {}",
                                            fileId, response.statusCode(), body))
                                    .map(body -> ResponseEntity.status(response.statusCode())
                                            .body(Flux.<DataBuffer>empty()));
                        }
                        HttpHeaders headers = new HttpHeaders();
                        MediaType contentType = response.headers().contentType().orElse(MediaType.APPLICATION_OCTET_STREAM);
                        headers.setContentType(contentType);
                        headers.setCacheControl("public, max-age=86400");
                        return Mono.just(ResponseEntity.status(response.statusCode())
                                .headers(headers)
                                .body(response.bodyToFlux(DataBuffer.class)));
                    });
                });
    }

    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    private record StoredFileWrapper(boolean success, StoredFileData data) {}

    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    private record StoredFileData(String id) {}
}
