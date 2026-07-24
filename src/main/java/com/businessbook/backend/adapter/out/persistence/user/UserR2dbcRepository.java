package com.businessbook.backend.adapter.out.persistence.user;

import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * R2DBC repository for user persistence.
 */
@Repository
public interface UserR2dbcRepository extends ReactiveCrudRepository<UserEntity, UUID> {

    Mono<UserEntity> findByEmail(String email);

    Mono<Boolean> existsByEmail(String email);

    @Modifying
    @Query("UPDATE \"user\" SET last_login_at = :lastLoginAt, last_login_ip = :lastLoginIp WHERE id = :id")
    Mono<Void> updateLastLogin(UUID id, Instant lastLoginAt, String lastLoginIp);

    @Modifying
    @Query("UPDATE \"user\" SET failed_login_attempts = failed_login_attempts + 1 WHERE id = :id")
    Mono<Void> incrementFailedLoginAttempts(UUID id);

    @Modifying
    @Query("UPDATE \"user\" SET failed_login_attempts = 0 WHERE id = :id")
    Mono<Void> resetFailedLoginAttempts(UUID id);

    @Modifying
    @Query("UPDATE \"user\" SET locked_until = :lockedUntil WHERE id = :id")
    Mono<Void> lockAccount(UUID id, Instant lockedUntil);
}
