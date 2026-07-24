package com.businessbook.backend.adapter.out.persistence.review;

import com.businessbook.backend.domain.review.model.ReviewReport;
import com.businessbook.backend.domain.review.port.out.ReviewReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Persistence adapter for ReviewReport.
 */
@Component
@RequiredArgsConstructor
public class ReviewReportPersistenceAdapter implements ReviewReportRepository {

    private final ReviewReportR2dbcRepository repository;
    private final ReviewReportMapper mapper;

    @Override
    public Mono<ReviewReport> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Flux<ReviewReport> findByReviewId(UUID reviewId) {
        return repository.findByReviewId(reviewId).map(mapper::toDomain);
    }

    @Override
    public Flux<ReviewReport> findByStatus(String status) {
        return repository.findByStatus(status).map(mapper::toDomain);
    }

    @Override
    public Flux<ReviewReport> findByReporterId(UUID reporterId) {
        return repository.findByReporterId(reporterId).map(mapper::toDomain);
    }

    @Override
    public Mono<Boolean> existsByReviewIdAndReporterId(UUID reviewId, UUID reporterId) {
        return repository.existsByReviewIdAndReporterId(reviewId, reporterId);
    }

    @Override
    public Mono<ReviewReport> save(ReviewReport report) {
        return repository.save(mapper.toEntity(report)).map(mapper::toDomain);
    }

    @Override
    public Mono<Void> deleteById(UUID id) {
        return repository.deleteById(id);
    }

    @Override
    public Mono<Long> countByReviewIdAndStatus(UUID reviewId, String status) {
        return repository.countByReviewIdAndStatus(reviewId, status);
    }
}
