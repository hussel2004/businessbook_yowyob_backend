package com.businessbook.backend.adapter.out.persistence.user;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;
import java.util.UUID;

@Repository
public interface VerificationTokenR2dbcRepository extends ReactiveCrudRepository<VerificationTokenEntity, UUID> {
    Mono<VerificationTokenEntity> findByToken(String token);

    Mono<Void> deleteByUserIdAndTokenType(UUID userId, String tokenType);
}
