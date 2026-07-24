package com.businessbook.backend.adapter.out.persistence.user;

import com.businessbook.backend.domain.user.model.VerificationToken;
import com.businessbook.backend.domain.user.port.out.VerificationTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class VerificationTokenPersistenceAdapter implements VerificationTokenRepository {

    private final VerificationTokenR2dbcRepository repository;

    @Override
    public Mono<VerificationToken> save(VerificationToken token) {
        return repository.save(toEntity(token))
                .map(this::toDomain);
    }

    @Override
    public Mono<VerificationToken> findByToken(String token) {
        return repository.findByToken(token)
                .map(this::toDomain);
    }

    @Override
    public Mono<Void> deleteByUserIdAndType(UUID userId, VerificationToken.TokenType type) {
        return repository.deleteByUserIdAndTokenType(userId, type.name());
    }

    private VerificationTokenEntity toEntity(VerificationToken domain) {
        return VerificationTokenEntity.builder()
                .id(domain.getId())
                .userId(domain.getUserId())
                .token(domain.getToken())
                .tokenType(domain.getTokenType().name())
                .expiresAt(domain.getExpiresAt())
                .createdAt(domain.getCreatedAt())
                .usedAt(domain.getUsedAt())
                .build();
    }

    private VerificationToken toDomain(VerificationTokenEntity entity) {
        return VerificationToken.builder()
                .id(entity.getId())
                .userId(entity.getUserId())
                .token(entity.getToken())
                .tokenType(VerificationToken.TokenType.valueOf(entity.getTokenType()))
                .expiresAt(entity.getExpiresAt())
                .createdAt(entity.getCreatedAt())
                .usedAt(entity.getUsedAt())
                .build();
    }
}
