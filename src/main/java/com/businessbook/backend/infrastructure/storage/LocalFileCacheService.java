package com.businessbook.backend.infrastructure.storage;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Cache local des fichiers envoyés sur kernel-core.
 *
 * <p>Raison d'être : le kernel exige un contexte utilisateur (JWT Bearer) sur TOUTE lecture de
 * fichier, or une balise {@code <img src="/api/uploads/kernel/{id}">} n'envoie jamais d'en-tête
 * Authorization. La lecture repartait donc systématiquement en 403 et l'aperçu restait cassé, même
 * pour l'utilisateur qui venait d'uploader. On conserve donc une copie locale au moment de l'upload
 * — le seul instant où le JWT est disponible — et on sert les lectures depuis cette copie.
 *
 * <p>kernel-core reste la source de vérité : le cache n'est qu'une couche de lecture, et
 * {@code fetchFileContent} sert de repli si la copie locale est absente (fichier uploadé avant la
 * mise en place du cache, ou volume réinitialisé).
 */
@Slf4j
@Service
public class LocalFileCacheService {

    /** Sous-dossier dédié, pour ne pas se mélanger aux uploads purement locaux. */
    private static final String CACHE_DIR = "kernel-cache";

    @Value("${app.upload.path:./uploads}")
    private String uploadPath;

    private Path cacheLocation;

    @PostConstruct
    public void init() {
        this.cacheLocation = Paths.get(uploadPath).toAbsolutePath().normalize().resolve(CACHE_DIR);
        try {
            Files.createDirectories(cacheLocation);
            log.info("Local file cache ready at {}", cacheLocation);
        } catch (IOException e) {
            // Non bloquant : sans cache, on retombe simplement sur le kernel.
            log.warn("Could not initialize local file cache at {} — falling back to kernel reads only",
                    cacheLocation, e);
        }
    }

    /**
     * Écrit le fichier reçu dans un emplacement temporaire du cache. Doit être appelé AVANT
     * l'envoi au kernel : le contenu d'un {@link FilePart} ne peut être consommé qu'une fois,
     * l'upload kernel se fera donc depuis ce fichier.
     */
    public Mono<Path> writeTemp(FilePart filePart, String filename) {
        return Mono.fromCallable(() -> {
            Files.createDirectories(cacheLocation);
            return cacheLocation.resolve("tmp-" + filename);
        })
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap(target -> filePart.transferTo(target).thenReturn(target));
    }

    /**
     * Renomme le fichier temporaire sous l'identifiant kernel, le rendant lisible par
     * {@link #find(UUID)}. Une erreur ici est volontairement non bloquante : l'upload a réussi
     * côté kernel, seul l'aperçu rapide serait perdu.
     */
    public Mono<Void> promote(Path tempPath, UUID fileId, String extension) {
        return Mono.fromRunnable(() -> {
            try {
                Path target = cacheLocation.resolve(fileId + (extension == null ? "" : extension));
                Files.move(tempPath, target, StandardCopyOption.REPLACE_EXISTING);
                log.debug("Cached kernel file {} at {}", fileId, target);
            } catch (IOException e) {
                log.warn("Could not cache kernel file {} locally: {}", fileId, e.getMessage());
                deleteQuietly(tempPath);
            }
        })
                .subscribeOn(Schedulers.boundedElastic())
                .then();
    }

    /**
     * Retrouve la copie locale d'un fichier kernel, quelle que soit son extension.
     */
    public Optional<Resource> find(UUID fileId) {
        if (cacheLocation == null || !Files.isDirectory(cacheLocation)) {
            return Optional.empty();
        }
        String prefix = fileId.toString();
        try (Stream<Path> files = Files.list(cacheLocation)) {
            return files
                    .filter(Files::isRegularFile)
                    .filter(p -> {
                        String name = p.getFileName().toString();
                        // {fileId} ou {fileId}.ext — jamais un préfixe d'un autre UUID
                        return name.equals(prefix) || name.startsWith(prefix + ".");
                    })
                    .findFirst()
                    .map(p -> (Resource) new FileSystemResource(p));
        } catch (IOException e) {
            log.warn("Could not read local file cache for {}: {}", fileId, e.getMessage());
            return Optional.empty();
        }
    }

    /** Supprime la copie locale d'un fichier kernel, s'il y en a une. */
    public void evict(UUID fileId) {
        find(fileId).ifPresent(resource -> {
            try {
                deleteQuietly(resource.getFile().toPath());
            } catch (IOException e) {
                log.warn("Could not evict cached file {}: {}", fileId, e.getMessage());
            }
        });
    }

    public void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("Could not delete temporary file {}: {}", path, e.getMessage());
        }
    }
}
