package com.businessbook.backend.adapter.out.persistence.user;

import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for user_role junction table.
 */
@Repository
public interface UserRoleR2dbcRepository extends ReactiveCrudRepository<UserRoleEntity, UUID> {

    Mono<UserRoleEntity> findByUserIdAndRoleIdAndOrganizationId(UUID userId, UUID roleId, UUID organizationId);

    reactor.core.publisher.Flux<UserRoleEntity> findByUserId(UUID userId);

    @Modifying
    @Query("DELETE FROM user_role WHERE user_id = :userId AND role_id = :roleId AND (organization_id = :organizationId OR (:organizationId IS NULL AND organization_id IS NULL))")
    Mono<Void> deleteByUserIdAndRoleIdAndOrganizationId(UUID userId, UUID roleId, UUID organizationId);
}
