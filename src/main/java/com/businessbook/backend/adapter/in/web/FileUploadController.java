package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.domain.verification.port.out.VerificationDocumentRepository;
import com.businessbook.backend.infrastructure.kernel.KernelFileStorageService;
import com.businessbook.backend.infrastructure.security.OrganizationAccess;
import com.businessbook.backend.infrastructure.storage.FileUploadService;
import com.businessbook.backend.infrastructure.storage.LocalFileCacheService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

/**
 * REST controller for file upload endpoints.
 */
@RestController
@RequestMapping("/api/uploads")
@RequiredArgsConstructor
@Tag(name = "Uploads", description = "File upload endpoints")
public class FileUploadController {

    private final FileUploadService fileUploadService;
    private final KernelFileStorageService kernelFileStorageService;
    private final LocalFileCacheService localFileCache;
    private final VerificationDocumentRepository verificationDocuments;
    private final OrganizationAccess organizationAccess;

    /**
     * Lecture d'un fichier stocké via kernel-core (MinIO).
     *
     * <p>Sert d'abord la copie locale écrite à l'upload. C'est la seule voie qui fonctionne pour un
     * aperçu : le kernel impose un JWT utilisateur sur toute lecture de fichier, or une balise
     * {@code <img>} n'envoie pas d'en-tête Authorization — l'appel direct au kernel repartait donc
     * en 403. On ne retombe sur le kernel que si la copie locale est absente (fichier antérieur au
     * cache, ou volume réinitialisé) — dans ce cas la lecture ne réussira que si un JWT est présent.
     *
     * <p>Une pièce déposée pour la vérification n'est lisible que par l'entreprise et l'administration.
     *
     * <p>GET /api/uploads/kernel/{fileId}
     */
    @GetMapping("/kernel/{fileId}")
    @Operation(summary = "Get kernel-stored file", description = "Read a file stored via kernel-core (local cache first)")
    public Mono<ResponseEntity<Object>> getKernelFile(@PathVariable UUID fileId) {
        return verificationDocuments.findOrganizationByFile(FileUploadService.LECTURE + fileId)
                .flatMap(entreprise -> organizationAccess.exiger(entreprise, OrganizationAccess.Droit.EDITER)
                        .thenReturn(CacheControl.noStore()))
                .defaultIfEmpty(CacheControl.maxAge(Duration.ofDays(1)).cachePublic())
                .flatMap(cache -> lire(fileId, cache));
    }

    private Mono<ResponseEntity<Object>> lire(UUID fileId, CacheControl cache) {
        return localFileCache.find(fileId)
                .map(resource -> Mono.just(ResponseEntity.ok()
                        .contentType(MediaTypeFactory.getMediaType(resource).orElse(MediaType.APPLICATION_OCTET_STREAM))
                        .cacheControl(cache)
                        .body((Object) resource)))
                .orElseGet(() -> kernelFileStorageService.fetchFileContent(fileId)
                        .map(response -> ResponseEntity.status(response.getStatusCode())
                                .headers(response.getHeaders())
                                .cacheControl(response.getStatusCode().is2xxSuccessful() ? cache : CacheControl.noStore())
                                .body((Object) response.getBody())));
    }

    /**
     * Upload a file with a specified category.
     * POST /api/uploads/{category}
     */
    @PostMapping(value = "/{category}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload file", description = "Upload a file to the specified category (services, organizations, etc.)")
    public Mono<Map<String, String>> uploadFile(
            @PathVariable String category,
            @RequestPart("file") FilePart file) {

        return fileUploadService.store(file, category)
                .map(url -> Map.of(
                        "url", url,
                        "filename", file.filename(),
                        "category", category));
    }

    /**
     * Upload service image.
     * POST /api/uploads/services
     */
    @PostMapping(value = "/services", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload service image", description = "Upload an image for a service")
    public Mono<Map<String, String>> uploadServiceImage(
            @RequestPart("file") FilePart file) {

        return fileUploadService.store(file, "services")
                .map(url -> Map.of(
                        "url", url,
                        "filename", file.filename()));
    }
}
