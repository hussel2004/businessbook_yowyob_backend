package com.businessbook.backend.domain.actor.service;

import com.businessbook.backend.domain.actor.model.Actor;
import com.businessbook.backend.domain.actor.port.in.ActorUseCase;
import com.businessbook.backend.domain.actor.port.out.ActorRepository;
import com.businessbook.backend.domain.actor.port.out.KernelActorSyncPort;
import com.businessbook.backend.domain.user.model.AccountType;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

/**
 * Service implementing actor (profile) use cases.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ActorService implements ActorUseCase {

    private final ActorRepository actorRepository;
    private final KernelActorSyncPort kernelSyncPort;

    @Override
    public Mono<Actor> getMyProfile(UUID userId) {
        return actorRepository.findByUserId(userId)
                .switchIfEmpty(Mono.error(new NotFoundException("Actor profile not found for user: " + userId)));
    }

    @Override
    public Mono<Actor> updateMyProfile(UUID userId, Actor update) {
        return actorRepository.findByUserId(userId)
                .switchIfEmpty(Mono.error(new NotFoundException("Actor profile not found for user: " + userId)))
                .flatMap(existing -> {
                    // Update allowed fields
                    if (update.getDisplayName() != null) {
                        existing.setDisplayName(update.getDisplayName());
                    }
                    if (update.getFirstName() != null) {
                        existing.setFirstName(update.getFirstName());
                    }
                    if (update.getLastName() != null) {
                        existing.setLastName(update.getLastName());
                    }
                    if (update.getBio() != null) {
                        existing.setBio(update.getBio());
                    }
                    if (update.getCity() != null) {
                        existing.setCity(update.getCity());
                    }
                    if (update.getCountryCode() != null) {
                        existing.setCountryCode(update.getCountryCode());
                    }
                    if (update.getLanguagePreference() != null) {
                        existing.setLanguagePreference(update.getLanguagePreference());
                    }
                    if (update.getTimezone() != null) {
                        existing.setTimezone(update.getTimezone());
                    }
                    existing.setUpdatedAt(Instant.now());
                    return actorRepository.save(existing);
                });
    }

    @Override
    public Mono<Actor> getPublicProfile(UUID actorId) {
        return actorRepository.findById(actorId)
                .switchIfEmpty(Mono.error(new NotFoundException("Actor not found: " + actorId)));
    }

    @Override
    public Mono<Actor> getOrCreateActor(UUID userId) {
        return actorRepository.findByUserId(userId)
                .flatMap(actor -> {
                    if (actor.getKernelBusinessActorId() != null) {
                        return Mono.just(actor);
                    }
                    // Actor exists but was never synced to kernel — sync now
                    String name = resolveActorName(actor);
                    return kernelSyncPort.registerBusinessActor(name)
                            .flatMap(kernelId -> {
                                actor.setKernelBusinessActorId(kernelId);
                                actor.setUpdatedAt(Instant.now());
                                return actorRepository.save(actor);
                            })
                            .onErrorResume(ex -> {
                                log.warn("Kernel actor sync failed for existing actor {} — login proceeds: {}",
                                        actor.getId(), ex.getMessage());
                                return Mono.just(actor);
                            });
                })
                .switchIfEmpty(Mono.defer(() -> {
                    log.info("Auto-provisioning actor for kernel user {}", userId);
                    Actor newActor = Actor.builder()
                            .userId(userId)
                            .actorType("individual")
                            .accountType(AccountType.VISITOR)
                            .createdAt(Instant.now())
                            .updatedAt(Instant.now())
                            .build();
                    return actorRepository.save(newActor)
                            .flatMap(saved -> kernelSyncPort.registerBusinessActor("BusinessBook User")
                                    .flatMap(kernelId -> {
                                        saved.setKernelBusinessActorId(kernelId);
                                        saved.setUpdatedAt(Instant.now());
                                        return actorRepository.save(saved);
                                    })
                                    .onErrorResume(ex -> {
                                        log.warn("Kernel actor sync failed for new actor {} — login proceeds: {}",
                                                saved.getId(), ex.getMessage());
                                        return Mono.just(saved);
                                    }));
                }));
    }

    @Override
    public Mono<Actor> becomeBusinessOwner(UUID userId) {
        return getOrCreateActor(userId)
                .flatMap(actor -> {
                    // Idempotent : même si déjà BUSINESS localement, on retente le relâchement des
                    // exigences d'approbation kernel (no-op si déjà fait) — permet de rattraper les
                    // comptes passés business owner avant l'introduction de ce mécanisme.
                    Mono<Actor> ensureBusiness = actor.getAccountType() == AccountType.BUSINESS
                            ? Mono.just(actor)
                            : Mono.defer(() -> {
                                actor.setAccountType(AccountType.BUSINESS);
                                actor.setUpdatedAt(Instant.now());
                                return actorRepository.save(actor);
                            });
                    return ensureBusiness.flatMap(saved -> kernelSyncPort.relaxTenantApprovalRequirements().thenReturn(saved));
                });
    }

    private String resolveActorName(Actor actor) {
        if (actor.getDisplayName() != null && !actor.getDisplayName().isBlank()) {
            return actor.getDisplayName();
        }
        String full = actor.getFullName();
        return (full != null && !full.isBlank()) ? full : "BusinessBook User";
    }

    @Override
    public Mono<Actor> updateAvatar(UUID userId, String avatarUrl, String thumbnailUrl) {
        return actorRepository.findByUserId(userId)
                .switchIfEmpty(Mono.error(new NotFoundException("Actor profile not found for user: " + userId)))
                .flatMap(existing -> {
                    existing.setAvatarUrl(avatarUrl);
                    existing.setAvatarThumbnailUrl(thumbnailUrl);
                    existing.setUpdatedAt(Instant.now());
                    return actorRepository.save(existing);
                });
    }
}
