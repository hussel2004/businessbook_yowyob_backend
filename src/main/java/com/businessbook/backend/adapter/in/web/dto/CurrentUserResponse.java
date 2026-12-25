package com.businessbook.backend.adapter.in.web.dto;

import com.businessbook.backend.domain.actor.model.Actor;
import com.businessbook.backend.infrastructure.security.AuthenticatedUser;

import java.util.List;
import java.util.UUID;

/**
 * Utilisateur connecté : ce que dit son jeton kernel, complété par son profil dans l'annuaire.
 *
 * @param id       identifiant du compte dans le kernel
 * @param actorId  identifiant du profil dans l'annuaire, celui que portent avis, messages et commandes
 */
public record CurrentUserResponse(
        UUID id,
        UUID actorId,
        UUID tenantId,
        UUID organizationId,
        List<String> permissions,
        String email,
        boolean emailVerified,
        String accountType,
        boolean isPlatformAdmin,
        boolean isPlatformSuperAdmin,
        String displayName,
        String firstName,
        String lastName,
        String avatarUrl,
        String city,
        String languagePreference,
        boolean isSuspended,
        String suspensionReason) {

    /** @param motifSuspension null si le compte est actif */
    public static CurrentUserResponse of(AuthenticatedUser user, Actor actor, String motifSuspension) {
        return new CurrentUserResponse(user.getId(), actor.getId(), user.getTenantId(), user.getOrganizationId(),
                user.getPermissions(), actor.getEmail(),
                // Le kernel refuse la connexion tant que l'adresse n'est pas confirmée
                true,
                actor.isBusinessOwner() ? "BUSINESS" : "VISITOR",
                user.isPlatformAdmin(), user.isPlatformSuperAdmin(),
                actor.getDisplayName(), actor.getFirstName(), actor.getLastName(), actor.getAvatarUrl(), actor.getCity(),
                actor.getLanguagePreference(), motifSuspension != null, motifSuspension);
    }
}
