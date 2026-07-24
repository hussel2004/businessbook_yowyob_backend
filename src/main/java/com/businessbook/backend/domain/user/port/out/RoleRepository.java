package com.businessbook.backend.domain.user.port.out;

import com.businessbook.backend.domain.user.model.Role;
import com.businessbook.backend.domain.user.model.UserRole;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface for role persistence operations.
 */
public interface RoleRepository {

    Mono<Role> findById(UUID id);

    Mono<Role> findByName(String name);

    Flux<Role> findAllByUserId(UUID userId);

    Mono<UserRole> assignRoleToUser(UUID userId, UUID roleId, UUID organizationId, UUID grantedBy);

    Mono<Void> removeRoleFromUser(UUID userId, UUID roleId, UUID organizationId);

    Mono<Boolean> userHasRole(UUID userId, String roleName);

    Mono<Boolean> userHasRoleInOrganization(UUID userId, String roleName, UUID organizationId);
}
