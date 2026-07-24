package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.infrastructure.kernel.KernelFileStorageService;
import com.businessbook.backend.infrastructure.storage.FileUploadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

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

    /**
     * Proxy de lecture pour les fichiers stockés via kernel-core (MinIO).
     * Public — kernel-core exige X-Client-Id/X-Api-Key que le navigateur ne peut pas fournir.
     * GET /api/uploads/kernel/{fileId}
     */
    @GetMapping("/kernel/{fileId}")
    @Operation(summary = "Get kernel-stored file", description = "Proxy read access to a file stored via kernel-core")
    public Mono<ResponseEntity<Flux<DataBuffer>>> getKernelFile(@PathVariable UUID fileId) {
        return kernelFileStorageService.fetchFileContent(fileId);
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

    /**
     * Delete a file.
     * DELETE /api/uploads/{category}/{filename}
     */
    @DeleteMapping("/{category}/{filename}")
    @Operation(summary = "Delete file", description = "Delete an uploaded file")
    public Mono<Map<String, Boolean>> deleteFile(
            @PathVariable String category,
            @PathVariable String filename) {

        return fileUploadService.delete(filename, category)
                .map(deleted -> Map.of("deleted", deleted));
    }
}
