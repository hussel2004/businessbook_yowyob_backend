package com.businessbook.backend.domain.user.port.in;

import com.businessbook.backend.domain.user.model.User;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface defining user management use cases.
 */
public interface UserUseCase {

    /**
     * Find a user by their ID.
     */
    Mono<User> findById(UUID id);

    /**
     * Find a user by their email.
     */
    Mono<User> verifyEmail(UUID id);

    Mono<User> findByEmail(String email);

    /**
     * Update user details.
     */
    Mono<User> update(UUID id, User user);

    /**
     * Deactivate a user account.
     */
    Mono<Void> deactivate(UUID id);

    /**
     * Reactivate a user account.
     */
    Mono<User> reactivate(UUID id);

    /**
     * Get all users (for admin).
     */
    Flux<User> findAll();

    /**
     * Suspend a user.
     */
    Mono<User> suspend(UUID id, String reason);

    /**
     * Unsuspend a user.
     */
    Mono<User> unsuspend(UUID id);

    /**
     * Delete a user permanently.
     */
    Mono<Void> delete(UUID id);
}
