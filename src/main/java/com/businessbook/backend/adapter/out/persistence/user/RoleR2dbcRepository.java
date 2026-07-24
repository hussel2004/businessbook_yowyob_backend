package com.businessbook.backend.adapter.out.persistence.user;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for role persistence.
 */
@Repository
public interface RoleR2dbcRepository extends ReactiveCrudRepository<RoleEntity, UUID> {

    Mono<RoleEntity> findByName(String name);

    @Query("""
                SELECT r.* FROM role r
                INNER JOIN user_role ur ON r.id = ur.role_id
                WHERE ur.user_id = :userId
                AND (ur.expires_at IS NULL OR ur.expires_at > NOW())
            """)
    Flux<RoleEntity> findAllByUserId(UUID userId);

    @Query("""
                SELECT COUNT(*) > 0 FROM user_role ur
                INNER JOIN role r ON ur.role_id = r.id
                WHERE ur.user_id = :userId AND r.name = :roleName
                AND (ur.expires_at IS NULL OR ur.expires_at > NOW())
            """)
    Mono<Boolean> userHasRole(UUID userId, String roleName);

    @Query("""
                SELECT COUNT(*) > 0 FROM user_role ur
                INNER JOIN role r ON ur.role_id = r.id
                WHERE ur.user_id = :userId
                AND r.name = :roleName
                AND ur.organization_id = :organizationId
                AND (ur.expires_at IS NULL OR ur.expires_at > NOW())
            """)
    Mono<Boolean> userHasRoleInOrganization(UUID userId, String roleName, UUID organizationId);
}
