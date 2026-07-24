package com.businessbook.backend.domain.review.port.out;

import com.businessbook.backend.domain.review.model.ReviewReport;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface for ReviewReport persistence operations.
 */
public interface ReviewReportRepository {

    /**
     * Find a report by ID.
     */
    Mono<ReviewReport> findById(UUID id);

    /**
     * Find all reports for a review.
     */
    Flux<ReviewReport> findByReviewId(UUID reviewId);

    /**
     * Find all pending reports (for moderation queue).
     */
    Flux<ReviewReport> findByStatus(String status);

    /**
     * Find reports by reporter.
     */
    Flux<ReviewReport> findByReporterId(UUID reporterId);

    /**
     * Check if a reporter has already reported a review.
     */
    Mono<Boolean> existsByReviewIdAndReporterId(UUID reviewId, UUID reporterId);

    /**
     * Save a report.
     */
    Mono<ReviewReport> save(ReviewReport report);

    /**
     * Delete a report.
     */
    Mono<Void> deleteById(UUID id);

    /**
     * Count pending reports for a review.
     */
    Mono<Long> countByReviewIdAndStatus(UUID reviewId, String status);
}
