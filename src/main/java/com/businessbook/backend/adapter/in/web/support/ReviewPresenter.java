package com.businessbook.backend.adapter.in.web.support;

import com.businessbook.backend.adapter.in.web.dto.ReviewResponse;
import com.businessbook.backend.domain.review.model.Review;
import com.businessbook.backend.domain.review.model.ReviewVote;
import com.businessbook.backend.infrastructure.security.SecurityContextUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Complète les avis avec la photo de l'auteur, la réponse de l'entreprise et le vote du visiteur connecté. */
@Component
@RequiredArgsConstructor
public class ReviewPresenter {

    private static final UUID ANONYME = new UUID(0, 0);

    private static final String COMPLEMENTS = """
            SELECT r.id, a.avatar_url, rr.id AS response_id, rr.content AS response, rr.created_at AS response_at,
                   (SELECT v.vote_type FROM review_vote v JOIN actor moi ON moi.id = v.actor_id
                    WHERE v.review_id = r.id AND moi.user_id = :userId LIMIT 1) AS my_vote
            FROM review r
            LEFT JOIN actor a ON a.id = r.author_id
            LEFT JOIN review_response rr ON rr.review_id = r.id AND COALESCE(rr.status, 'visible') = 'visible'
            WHERE r.id IN (:ids)""";

    private record Complement(UUID id, String photo, UUID reponseId, String reponse, Instant reponseLe, String vote) {
        static final Complement VIDE = new Complement(null, null, null, null, null, null);
    }

    private final DatabaseClient databaseClient;

    public Mono<ReviewResponse> present(Review review) {
        return present(List.of(review)).next();
    }

    public Flux<ReviewResponse> present(Flux<Review> reviews) {
        return reviews.collectList().flatMapMany(this::present);
    }

    private Flux<ReviewResponse> present(List<Review> reviews) {
        if (reviews.isEmpty()) {
            return Flux.empty();
        }
        return SecurityContextUtils.getActorId().defaultIfEmpty(ANONYME)
                .flatMapMany(userId -> databaseClient.sql(COMPLEMENTS)
                        .bind("userId", userId)
                        .bind("ids", reviews.stream().map(Review::getId).toList())
                        .map((row, meta) -> new Complement(row.get("id", UUID.class),
                                row.get("avatar_url", String.class), row.get("response_id", UUID.class),
                                row.get("response", String.class), row.get("response_at", Instant.class),
                                row.get("my_vote", String.class)))
                        .all())
                .collectMap(Complement::id)
                .flatMapIterable(complements -> reviews.stream()
                        .map(r -> toResponse(r, complements.getOrDefault(r.getId(), Complement.VIDE)))
                        .toList());
    }

    private static ReviewResponse toResponse(Review review, Complement c) {
        String vote = c.vote() == null ? null : ReviewVote.VOTE_HELPFUL.equals(c.vote()) ? "helpful" : "unhelpful";
        return new ReviewResponse(
                review.getId(), review.getReviewableType(), review.getReviewableId(), review.getAuthorId(),
                review.getAuthorName(), c.photo(), review.getRating(), review.getTitle(), review.getContent(),
                review.getIsVerifiedPurchase(), review.getVisitDate(), review.getStatus(),
                review.getHelpfulCount(), review.getNotHelpfulCount(), review.getCreatedAt(), review.getUpdatedAt(),
                c.reponseId(), c.reponse(), c.reponseLe(), vote);
    }
}
