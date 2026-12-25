package com.businessbook.backend.adapter.out.persistence.promotion;

import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * R2DBC repository for Promotion entities.
 */
@Repository
public interface PromotionR2dbcRepository extends R2dbcRepository<PromotionEntity, UUID> {

    Mono<PromotionEntity> findByPromoCode(String promoCode);

    @Query("SELECT * FROM promotion WHERE organization_id = :organizationId " +
            "ORDER BY created_at DESC LIMIT :limit OFFSET :offset")
    Flux<PromotionEntity> findByOrganizationId(UUID organizationId, int offset, int limit);

    @Query("SELECT p.* FROM promotion p JOIN organization o ON o.id = p.organization_id AND o.deleted_at IS NULL " +
            "AND COALESCE(o.status, 'pending') <> 'suspended' WHERE " + EN_COURS +
            " ORDER BY p.created_at DESC LIMIT :limit OFFSET :offset")
    Flux<PromotionEntity> findActive(int offset, int limit);

    // Les promotions épinglées par l'entreprise d'abord, puis celles qui finissent bientôt
    @Query("SELECT p.* FROM promotion p JOIN organization o ON o.id = p.organization_id AND o.deleted_at IS NULL " +
            "AND COALESCE(o.status, 'pending') <> 'suspended' WHERE " + EN_COURS +
            " ORDER BY p.is_featured DESC NULLS LAST, p.end_date LIMIT :limit")
    Flux<PromotionEntity> findFeatured(int limit);

    @Query("SELECT COUNT(*) FROM promotion WHERE status = 'active' AND start_date <= NOW() AND end_date >= NOW()")
    Mono<Long> countActive();

    Mono<Long> countByOrganizationId(UUID organizationId);

    @Query("UPDATE promotion SET current_uses = current_uses + 1 WHERE id = :id")
    Mono<Integer> incrementUseCount(UUID id);

    String EN_COURS = "p.status = 'active' AND p.start_date <= NOW() AND p.end_date >= NOW()";

    String PUBLIQUES = """
            FROM promotion p JOIN organization o ON o.id = p.organization_id
              AND o.deleted_at IS NULL AND COALESCE(o.status, 'pending') <> 'suspended'
            WHERE """ + " " + EN_COURS + "\n" + """
            AND (:categorie = '' OR EXISTS (
                SELECT 1 FROM organization_category oc JOIN business_category bc ON bc.id = oc.category_id
                WHERE oc.organization_id = o.id
                  AND (LOWER(bc.slug) = LOWER(:categorie) OR CAST(bc.id AS text) = LOWER(:categorie))))""";

    @Query("SELECT p.* FROM promotion p WHERE p.organization_id = :organizationId AND " + EN_COURS
            + " ORDER BY p.end_date LIMIT :limit OFFSET :offset")
    Flux<PromotionEntity> findVisibleByOrganizationId(UUID organizationId, int offset, int limit);

    @Query("SELECT COUNT(*) FROM promotion p WHERE p.organization_id = :organizationId AND " + EN_COURS)
    Mono<Long> countVisibleByOrganizationId(UUID organizationId);

    @Query("SELECT p.* " + PUBLIQUES + " ORDER BY p.is_featured DESC NULLS LAST, p.created_at DESC LIMIT :limit OFFSET :offset")
    Flux<PromotionEntity> findPublic(String categorie, int offset, int limit);

    @Query("SELECT COUNT(*) " + PUBLIQUES)
    Mono<Long> countPublic(String categorie);
}
