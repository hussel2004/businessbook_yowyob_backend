package com.businessbook.backend.domain.user.port.out;

import com.businessbook.backend.domain.user.model.User;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface for user persistence operations.
 */
public interface UserRepository {

    Mono<User> findById(UUID id);

    Mono<User> findByEmail(String email);

    Mono<Boolean> existsByEmail(String email);

    Mono<User> save(User user);

    Mono<Void> updateLastLogin(UUID userId, String ipAddress);

    Mono<Void> incrementFailedLoginAttempts(UUID userId);

    Mono<Void> resetFailedLoginAttempts(UUID userId);

    Mono<Void> lockAccount(UUID userId, java.time.Instant until);

    reactor.core.publisher.Flux<User> findAll();
}
