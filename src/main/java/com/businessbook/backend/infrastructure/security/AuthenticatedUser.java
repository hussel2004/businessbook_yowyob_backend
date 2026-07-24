package com.businessbook.backend.infrastructure.security;

import lombok.Getter;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Représente l'utilisateur authentifié via le kernel YowYob.
 * Alimenté depuis les claims du JWT kernel : sub (id), tid (tenantId), oid (orgId), permissions[].
 */
@Getter
public class AuthenticatedUser {

    /**
     * Codes de permission kernel réservés au panel admin BusinessBook (namespacés pour ne pas
     * entrer en collision avec les rôles génériques d'autres services de l'écosystème YowYob,
     * ex. ROLE_ORGANIZATION_ADMIN qui désigne l'admin d'UNE organisation, pas de la plateforme).
     * Provisionnés côté kernel via POST /api/administration/roles pour le tenant plateforme.
     */
    private static final String ADMIN_PERMISSION = "BUSINESSBOOK_PLATFORM_ADMIN";
    private static final String SUPER_ADMIN_PERMISSION = "BUSINESSBOOK_PLATFORM_SUPER_ADMIN";

    // Le kernel émet en parallèle la forme nue ("X") et la forme ROLE_ ("ROLE_X") pour chaque
    // permission — on vérifie les deux formes pour rester robuste au format exact renvoyé.
    private static final Set<String> ADMIN_PERMISSION_CODES = Set.of(
            ADMIN_PERMISSION, "ROLE_" + ADMIN_PERMISSION);
    private static final Set<String> SUPER_ADMIN_PERMISSION_CODES = Set.of(
            SUPER_ADMIN_PERMISSION, "ROLE_" + SUPER_ADMIN_PERMISSION);

    private final UUID id;
    private final UUID tenantId;
    private final UUID organizationId; // null si aucune organisation sélectionnée
    private final List<String> permissions;
    private final String rawToken; // JWT brut, nécessaire pour les appels serveur→kernel

    public AuthenticatedUser(UUID id, UUID tenantId, UUID organizationId, List<String> permissions, String rawToken) {
        this.id = id;
        this.tenantId = tenantId;
        this.organizationId = organizationId;
        this.permissions = permissions != null ? permissions : List.of();
        this.rawToken = rawToken;
    }

    /**
     * True si le kernel a accordé à cet utilisateur le rôle plateforme "admin BusinessBook"
     * (ou super-admin, qui inclut implicitement les droits admin).
     */
    public boolean isPlatformAdmin() {
        return isPlatformSuperAdmin() || permissions.stream().anyMatch(ADMIN_PERMISSION_CODES::contains);
    }

    /**
     * True si le kernel a accordé à cet utilisateur le rôle plateforme "super-admin BusinessBook".
     */
    public boolean isPlatformSuperAdmin() {
        return permissions.stream().anyMatch(SUPER_ADMIN_PERMISSION_CODES::contains);
    }
}
