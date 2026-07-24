package com.businessbook.backend.domain.user.port.out;

import com.businessbook.backend.domain.user.model.VerificationToken;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface VerificationTokenRepository {
    Mono<VerificationToken> save(VerificationToken token);

    Mono<VerificationToken> findByToken(String token);

    Mono<Void> deleteByUserIdAndType(UUID userId, VerificationToken.TokenType type);
}
