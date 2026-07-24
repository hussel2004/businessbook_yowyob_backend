package com.businessbook.backend.adapter.out.persistence.review;

import com.businessbook.backend.domain.review.model.RatingSummary;
import com.businessbook.backend.domain.review.port.out.RatingSummaryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

/**
 * Persistence adapter for RatingSummary.
 */
@Component
@RequiredArgsConstructor
public class RatingSummaryPersistenceAdapter implements RatingSummaryRepository {

    private final RatingSummaryR2dbcRepository repository;
    private final RatingSummaryMapper mapper;

    @Override
    public Mono<RatingSummary> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Mono<RatingSummary> findByRatableTypeAndRatableId(String ratableType, UUID ratableId) {
        return repository.findByRatableTypeAndRatableId(ratableType, ratableId)
                .map(mapper::toDomain);
    }

    @Override
    public Mono<RatingSummary> save(RatingSummary summary) {
        return repository.save(mapper.toEntity(summary)).map(mapper::toDomain);
    }

    @Override
    public Mono<Void> deleteByRatableTypeAndRatableId(String ratableType, UUID ratableId) {
        return repository.deleteByRatableTypeAndRatableId(ratableType, ratableId);
    }

    @Override
    public Mono<RatingSummary> upsert(String ratableType, UUID ratableId, Short oldRating, Short newRating) {
        return repository.findByRatableTypeAndRatableId(ratableType, ratableId)
                .switchIfEmpty(Mono.defer(() -> {
                    // Create new summary entity
                    RatingSummaryEntity newEntity = RatingSummaryEntity.builder()
                            .id(UUID.randomUUID())
                            .ratableType(ratableType)
                            .ratableId(ratableId)
                            .totalRatings(0)
                            .rating1Count(0)
                            .rating2Count(0)
                            .rating3Count(0)
                            .rating4Count(0)
                            .rating5Count(0)
                            .updatedAt(Instant.now())
                            .build();
                    return repository.save(newEntity);
                }))
                .flatMap(entity -> {
                    // Decrement old rating count if provided
                    if (oldRating != null) {
                        switch (oldRating) {
                            case 1 -> entity.setRating1Count(Math.max(0, entity.getRating1Count() - 1));
                            case 2 -> entity.setRating2Count(Math.max(0, entity.getRating2Count() - 1));
                            case 3 -> entity.setRating3Count(Math.max(0, entity.getRating3Count() - 1));
                            case 4 -> entity.setRating4Count(Math.max(0, entity.getRating4Count() - 1));
                            case 5 -> entity.setRating5Count(Math.max(0, entity.getRating5Count() - 1));
                        }
                    }

                    // Increment new rating count if provided
                    if (newRating != null) {
                        switch (newRating) {
                            case 1 -> entity.setRating1Count(entity.getRating1Count() + 1);
                            case 2 -> entity.setRating2Count(entity.getRating2Count() + 1);
                            case 3 -> entity.setRating3Count(entity.getRating3Count() + 1);
                            case 4 -> entity.setRating4Count(entity.getRating4Count() + 1);
                            case 5 -> entity.setRating5Count(entity.getRating5Count() + 1);
                        }
                    }

                    // Recalculate total and average
                    int total = entity.getRating1Count() + entity.getRating2Count()
                            + entity.getRating3Count() + entity.getRating4Count() + entity.getRating5Count();
                    entity.setTotalRatings(total);

                    if (total > 0) {
                        int sum = entity.getRating1Count() * 1 + entity.getRating2Count() * 2
                                + entity.getRating3Count() * 3 + entity.getRating4Count() * 4
                                + entity.getRating5Count() * 5;
                        entity.setAverageRating(BigDecimal.valueOf(sum)
                                .divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP));
                    } else {
                        entity.setAverageRating(BigDecimal.ZERO);
                    }

                    entity.setUpdatedAt(Instant.now());

                    return repository.save(entity);
                })
                .map(mapper::toDomain);
    }
}
