package com.businessbook.backend.infrastructure.security;

import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Component
public class SecurityContextUtils {

    public Mono<AuthenticatedUser> getCurrentUser() {
        return ReactiveSecurityContextHolder.getContext()
                .map(ctx -> ctx.getAuthentication().getPrincipal())
                .filter(p -> p instanceof AuthenticatedUser)
                .map(p -> (AuthenticatedUser) p);
    }

    public Mono<UUID> getCurrentUserId() {
        return getCurrentUser().map(AuthenticatedUser::getId);
    }

    public Mono<UUID> getCurrentTenantId() {
        return getCurrentUser().map(AuthenticatedUser::getTenantId);
    }

    public Mono<UUID> getCurrentOrganizationId() {
        return getCurrentUser()
                .mapNotNull(AuthenticatedUser::getOrganizationId);
    }

    /** Alias backward-compat : retourne le userId kernel (ex-actorId). */
    public Mono<UUID> getCurrentActorId() {
        return getCurrentUserId();
    }

    public static Mono<UUID> getActorId() {
        return ReactiveSecurityContextHolder.getContext()
                .map(ctx -> ctx.getAuthentication().getPrincipal())
                .filter(p -> p instanceof AuthenticatedUser)
                .map(p -> ((AuthenticatedUser) p).getId());
    }
}
