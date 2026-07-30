package com.businessbook.backend.infrastructure.storage;

import com.businessbook.backend.infrastructure.kernel.KernelFileStorageService;
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import jakarta.annotation.PostConstruct;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.UUID;

/**
 * Service for handling file uploads to Cloudinary, or kernel-core (MinIO) as fallback.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileUploadService {

    private final KernelFileStorageService kernelFileStorageService;
    private final LocalFileCacheService localFileCache;

    @Value("${app.upload.path:./uploads}")
    private String uploadPath;

    @Value("${app.upload.base-url:/uploads}")
    private String baseUrl;

    private Path rootLocation;

    // Bean absent (pas de credentials Cloudinary configurées) => null, et on
    // bascule sur kernel-core. Voir CloudinaryConfig.cloudinary().
    @Autowired(required = false)
    private Cloudinary cloudinary;

    @PostConstruct
    public void init() {
        this.rootLocation = Paths.get(uploadPath).toAbsolutePath().normalize();
        try {
            Files.createDirectories(rootLocation);
            if (cloudinary != null) {
                log.info("Cloudinary configured. Using Cloudinary for uploads.");
            } else {
                log.info("Cloudinary NOT configured. Using kernel-core (MinIO) for uploads.");
            }
        } catch (IOException e) {
            log.error("Could not initialize storage location", e);
            throw new RuntimeException("Could not initialize storage location", e);
        }
    }

    /**
     * Store a file and return the public URL.
     */
    public Mono<String> store(FilePart filePart, String subDirectory) {
        String originalFilename = filePart.filename();
        String extension = getFileExtension(originalFilename);
        String newFilename = UUID.randomUUID().toString() + extension;

        // If Cloudinary is available, use it
        if (cloudinary != null) {
            return uploadToCloudinary(filePart, subDirectory, newFilename);
        }

        // Fallback: kernel-core file storage (MinIO en interne).
        // On écrit d'abord une copie locale, puis on envoie CE fichier au kernel : le contenu d'un
        // FilePart ne se consomme qu'une fois, et la copie sert ensuite d'aperçu (le kernel refuse
        // toute lecture sans JWT, que les balises <img> n'envoient jamais).
        return localFileCache.writeTemp(filePart, newFilename)
                .flatMap(tempPath -> kernelFileStorageService
                        .uploadFile(tempPath, originalFilename, filePart.headers().getContentType(), subDirectory)
                        .flatMap(fileId -> localFileCache.promote(tempPath, fileId, extension)
                                .thenReturn("/api/uploads/kernel/" + fileId))
                        .onErrorResume(e -> {
                            localFileCache.deleteQuietly(tempPath);
                            return Mono.error(e);
                        }))
                .doOnSuccess(url -> log.info("File stored via kernel-core: {}", url))
                .doOnError(e -> log.error("Failed to store file via kernel-core: {}", originalFilename, e));
    }

    private Mono<String> uploadToCloudinary(FilePart filePart, String subDirectory, String newFilename) {
        return Mono.fromCallable(() -> {
            // Convert to temporary file for upload
            // Note: Cloudinary also supports uploading streams, but FilePart is easier to
            // save to temp file
            Path tempFile = Files.createTempFile("upload-", newFilename);
            return tempFile;
        })
                .subscribeOn(reactor.core.scheduler.Schedulers.boundedElastic())
                .flatMap(tempPath -> {
                    return filePart.transferTo(tempPath)
                            .then(Mono.fromCallable(() -> {
                                try {
                                    // Upload to Cloudinary
                                    Map params = ObjectUtils.asMap(
                                            "public_id", getPublicId(subDirectory, newFilename),
                                            "folder",
                                            subDirectory != null ? "businessbook/" + subDirectory : "businessbook",
                                            "overwrite", true,
                                            "resource_type", "auto");

                                    Map uploadResult = cloudinary.uploader().upload(tempPath.toFile(), params);

                                    // Delete temp file
                                    Files.deleteIfExists(tempPath);

                                    // Return secure URL
                                    return (String) uploadResult.get("secure_url");
                                } catch (Exception e) {
                                    // Clean up temp file
                                    try {
                                        Files.deleteIfExists(tempPath);
                                    } catch (IOException ignored) {
                                    }
                                    throw new RuntimeException("Cloudinary upload failed", e);
                                }
                            }));
                })
                .doOnSuccess(url -> log.info("File stored in Cloudinary: {}", url));
    }

    private String getPublicId(String subDirectory, String filename) {
        // Remove extension for public_id
        String nameWithoutExt = filename;
        if (filename.contains(".")) {
            nameWithoutExt = filename.substring(0, filename.lastIndexOf('.'));
        }
        return nameWithoutExt;
    }

    /**
     * Load a file as a Resource.
     * Note: Does not support loading from Cloudinary (client accesses URL
     * directly).
     * Used only for local development fallback.
     */
    public Mono<Resource> loadAsResource(String filename, String subDirectory) {
        return Mono.fromCallable(() -> {
            Path targetDir = subDirectory != null
                    ? rootLocation.resolve(subDirectory)
                    : rootLocation;
            Path file = targetDir.resolve(filename).normalize();

            Resource resource = new UrlResource(file.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            } else {
                throw new RuntimeException("File not found: " + filename);
            }
        });
    }

    /**
     * Delete a file.
     */
    public Mono<Boolean> delete(String filename, String subDirectory) {
        if (cloudinary != null) {
            return Mono.fromCallable(() -> {
                try {
                    String publicId = "businessbook/" + (subDirectory != null ? subDirectory + "/" : "")
                            + getPublicId(subDirectory, filename);
                    cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
                    return true;
                } catch (Exception e) {
                    log.error("Failed to delete from Cloudinary: {}", filename, e);
                    return false;
                }
            }).subscribeOn(reactor.core.scheduler.Schedulers.boundedElastic());
        }

        return Mono.fromCallable(() -> {
            Path targetDir = subDirectory != null
                    ? rootLocation.resolve(subDirectory)
                    : rootLocation;
            Path file = targetDir.resolve(filename).normalize();
            return Files.deleteIfExists(file);
        })
                .doOnSuccess(deleted -> {
                    if (deleted) {
                        log.info("File deleted locally: {}", filename);
                    }
                });
    }

    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf("."));
    }
}
