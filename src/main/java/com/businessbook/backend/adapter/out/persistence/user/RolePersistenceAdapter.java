package com.businessbook.backend.adapter.out.persistence.user;

import com.businessbook.backend.domain.user.model.Role;
import com.businessbook.backend.domain.user.model.UserRole;
import com.businessbook.backend.domain.user.port.out.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * Persistence adapter implementing the RoleRepository port.
 */
@Component
@RequiredArgsConstructor
public class RolePersistenceAdapter implements RoleRepository {

    private final RoleR2dbcRepository roleRepository;
    private final UserRoleR2dbcRepository userRoleRepository;
    private final RoleMapper roleMapper;

    @Override
    public Mono<Role> findById(UUID id) {
        return roleRepository.findById(id)
                .map(roleMapper::toDomain);
    }

    @Override
    public Mono<Role> findByName(String name) {
        return roleRepository.findByName(name)
                .map(roleMapper::toDomain);
    }

    @Override
    public Flux<Role> findAllByUserId(UUID userId) {
        return roleRepository.findAllByUserId(userId)
                .map(roleMapper::toDomain);
    }

    @Override
    public Mono<UserRole> assignRoleToUser(UUID userId, UUID roleId, UUID organizationId, UUID grantedBy) {
        UserRoleEntity entity = UserRoleEntity.builder()
                .userId(userId)
                .roleId(roleId)
                .organizationId(organizationId)
                .grantedAt(Instant.now())
                .grantedBy(grantedBy)
                .build();
        return userRoleRepository.save(entity)
                .map(roleMapper::toDomain);
    }

    @Override
    public Mono<Void> removeRoleFromUser(UUID userId, UUID roleId, UUID organizationId) {
        return userRoleRepository.deleteByUserIdAndRoleIdAndOrganizationId(userId, roleId, organizationId);
    }

    @Override
    public Mono<Boolean> userHasRole(UUID userId, String roleName) {
        return roleRepository.userHasRole(userId, roleName);
    }

    @Override
    public Mono<Boolean> userHasRoleInOrganization(UUID userId, String roleName, UUID organizationId) {
        return roleRepository.userHasRoleInOrganization(userId, roleName, organizationId);
    }
}
