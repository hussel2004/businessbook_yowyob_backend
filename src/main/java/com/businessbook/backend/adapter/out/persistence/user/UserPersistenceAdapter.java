package com.businessbook.backend.adapter.out.persistence.user;

import com.businessbook.backend.domain.user.model.User;
import com.businessbook.backend.domain.user.port.out.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * Persistence adapter implementing the UserRepository port.
 */
@Component
@RequiredArgsConstructor
public class UserPersistenceAdapter implements UserRepository {

    private final UserR2dbcRepository userRepository;
    private final UserMapper userMapper;

    @Override
    public Mono<User> findById(UUID id) {
        return userRepository.findById(id)
                .map(userMapper::toDomain);
    }

    @Override
    public Mono<User> findByEmail(String email) {
        return userRepository.findByEmail(email)
                .map(userMapper::toDomain);
    }

    @Override
    public Mono<Boolean> existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    @Override
    public Mono<User> save(User user) {
        UserEntity entity = userMapper.toEntity(user);
        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(Instant.now());
        }
        entity.setUpdatedAt(Instant.now());
        return userRepository.save(entity)
                .map(userMapper::toDomain);
    }

    @Override
    public Mono<Void> updateLastLogin(UUID userId, String ipAddress) {
        return userRepository.updateLastLogin(userId, Instant.now(), ipAddress);
    }

    @Override
    public Mono<Void> incrementFailedLoginAttempts(UUID userId) {
        return userRepository.incrementFailedLoginAttempts(userId);
    }

    @Override
    public Mono<Void> resetFailedLoginAttempts(UUID userId) {
        return userRepository.resetFailedLoginAttempts(userId);
    }

    @Override
    public Mono<Void> lockAccount(UUID userId, Instant until) {
        return userRepository.lockAccount(userId, until);
    }

    @Override
    public reactor.core.publisher.Flux<User> findAll() {
        return userRepository.findAll()
                .map(userMapper::toDomain);
    }
}
