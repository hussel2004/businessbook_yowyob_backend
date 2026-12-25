package com.businessbook.backend.domain.actor.port.out;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface KernelActorSyncPort {

    record KernelOrgSnapshot(UUID kernelOrgId, String code, String longName, String shortName) {}

    /** Compte connecté, tel que le kernel le connaît ; l'adresse y est vérifiée. */
    record KernelAccount(String email, String username) {}

    Mono<KernelAccount> currentAccount();
    Mono<UUID> registerBusinessActor(String name);
    Mono<UUID> registerOrganization(UUID businessActorId, String code, String longName, String shortName);
    Flux<KernelOrgSnapshot> listOrganizations(UUID businessActorId);
    Mono<Void> deleteOrganization(UUID kernelOrgId);

    /**
     * Désactive, pour le tenant de l'utilisateur courant, l'exigence kernel d'approbation
     * manuelle du business actor / de l'organisation (par défaut à true pour tout nouveau
     * tenant — bloquant pour un modèle self-service où chaque utilisateur est seul propriétaire
     * de son tenant et détient déjà tenant:admin). No-op si déjà désactivé.
     */
    Mono<Void> relaxTenantApprovalRequirements();
}
