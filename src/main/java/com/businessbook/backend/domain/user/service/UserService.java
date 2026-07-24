package com.businessbook.backend.domain.user.service;

import com.businessbook.backend.domain.user.model.User;
import com.businessbook.backend.domain.user.port.in.UserUseCase;
import com.businessbook.backend.domain.user.port.out.UserRepository;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * Service implementing user management use cases.
 */
@Service
@RequiredArgsConstructor
public class UserService implements UserUseCase {

    private final UserRepository userRepository;

    @Override
    public Mono<User> findById(UUID id) {
        return userRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("User not found: " + id)));
    }

    @Override
    public Mono<User> findByEmail(String email) {
        return userRepository.findByEmail(email)
                .switchIfEmpty(Mono.error(new NotFoundException("User not found: " + email)));
    }

    @Override
    public Mono<User> update(UUID id, User user) {
        return userRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("User not found: " + id)))
                .flatMap(existing -> {
                    // Update allowed fields
                    if (user.getPhoneNumber() != null) {
                        existing.setPhoneNumber(user.getPhoneNumber());
                    }
                    existing.setUpdatedAt(Instant.now());
                    return userRepository.save(existing);
                });
    }

    @Override
    public Mono<Void> deactivate(UUID id) {
        return userRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("User not found: " + id)))
                .flatMap(user -> {
                    user.setIsActive(false);
                    user.setUpdatedAt(Instant.now());
                    return userRepository.save(user);
                })
                .then();
    }

    @Override
    public Mono<User> reactivate(UUID id) {
        return userRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("User not found: " + id)))
                .flatMap(user -> {
                    user.setIsActive(true);
                    user.setUpdatedAt(Instant.now());
                    return userRepository.save(user);
                });
    }

    @Override
    public Flux<User> findAll() {
        return userRepository.findAll()
                .filter(user -> user.getDeletedAt() == null);
    }

    @Override
    public Mono<User> verifyEmail(UUID id) {
        return userRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("User", id)))
                .flatMap(user -> {
                    user.setEmailVerifiedAt(Instant.now());
                    user.setEmailVerificationToken(null);
                    return userRepository.save(user);
                });
    }

    @Override
    public Mono<User> suspend(UUID id, String reason) {
        return userRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("User not found: " + id)))
                .flatMap(user -> {
                    user.setIsSuspended(true);
                    user.setIsActive(false); // Ensure user is marked inactive
                    user.setSuspensionReason(reason);
                    user.setSuspendedAt(Instant.now());
                    user.setUpdatedAt(Instant.now());
                    return userRepository.save(user);
                });
    }

    @Override
    public Mono<User> unsuspend(UUID id) {
        return userRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("User not found: " + id)))
                .flatMap(user -> {
                    user.setIsSuspended(false);
                    user.setIsActive(true); // Reactivate user
                    user.setSuspensionReason(null);
                    user.setSuspendedAt(null);
                    user.setUpdatedAt(Instant.now());
                    return userRepository.save(user);
                });
    }

    @Override
    public Mono<Void> delete(UUID id) {
        return userRepository.findById(id)
                .switchIfEmpty(Mono.error(new NotFoundException("User not found: " + id)))
                .flatMap(user -> {
                    user.setDeletedAt(Instant.now());
                    user.setIsActive(false);
                    user.setUpdatedAt(Instant.now());
                    // Optionally obfuscate PII if privacy is concern, but for now just soft delete
                    return userRepository.save(user);
                })
                .then();
    }
}
