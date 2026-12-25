package com.businessbook.backend.adapter.out.persistence.promotion;

import com.businessbook.backend.adapter.out.persistence.organization.OrganizationSql;
import org.springframework.data.r2dbc.repository.Modifying;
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

    Flux<PromotionEntity> findByPromoCode(String promoCode);

    @Query("SELECT * FROM promotion WHERE organization_id = :organizationId " +
            "ORDER BY created_at DESC LIMIT :limit OFFSET :offset")
    Flux<PromotionEntity> findByOrganizationId(UUID organizationId, int offset, int limit);

    @Query("SELECT p.* FROM promotion p JOIN organization o ON o.id = p.organization_id AND o.deleted_at IS NULL " +
            "AND COALESCE(o.status, 'pending') <> 'suspended' WHERE " + EN_COURS +
            " ORDER BY p.created_at DESC LIMIT :limit OFFSET :offset")
    Flux<PromotionEntity> findActive(int offset, int limit);

    // Les entreprises mises en avant d'abord, puis les promotions qui finissent bientôt
    @Query("SELECT p.* FROM promotion p JOIN organization o ON o.id = p.organization_id AND o.deleted_at IS NULL " +
            "AND COALESCE(o.status, 'pending') <> 'suspended' WHERE " + EN_COURS +
            " ORDER BY " + OrganizationSql.MISE_EN_AVANT + " DESC, p.end_date LIMIT :limit")
    Flux<PromotionEntity> findFeatured(int limit);

    @Query("SELECT COUNT(*) FROM promotion WHERE status = 'active' AND start_date <= NOW() AND end_date >= NOW()")
    Mono<Long> countActive();

    Mono<Long> countByOrganizationId(UUID organizationId);

    /** Rend 0 quand la limite d'utilisations est déjà atteinte. */
    @Modifying
    @Query("UPDATE promotion SET current_uses = COALESCE(current_uses, 0) + 1 " +
            "WHERE id = :id AND (max_uses IS NULL OR COALESCE(current_uses, 0) < max_uses)")
    Mono<Integer> incrementUseCount(UUID id);

    String EN_COURS = "p.status = 'active' AND p.start_date <= NOW() AND p.end_date >= NOW() "
            + "AND (p.max_uses IS NULL OR COALESCE(p.current_uses, 0) < p.max_uses)";

    String PUBLIQUES = """
            FROM promotion p JOIN organization o ON o.id = p.organization_id
              AND o.deleted_at IS NULL AND COALESCE(o.status, 'pending') <> 'suspended'
            WHERE """ + " " + EN_COURS + "\n" + """
            AND (:categorie = '' OR """ + " " + OrganizationSql.DANS_CATEGORIE + ")";

    @Query("SELECT p.* FROM promotion p WHERE p.organization_id = :organizationId AND " + EN_COURS
            + " ORDER BY p.end_date LIMIT :limit OFFSET :offset")
    Flux<PromotionEntity> findVisibleByOrganizationId(UUID organizationId, int offset, int limit);

    @Query("SELECT COUNT(*) FROM promotion p WHERE p.organization_id = :organizationId AND " + EN_COURS)
    Mono<Long> countVisibleByOrganizationId(UUID organizationId);

    @Query("SELECT p.* " + PUBLIQUES + " ORDER BY " + OrganizationSql.MISE_EN_AVANT + " DESC, p.created_at DESC LIMIT :limit OFFSET :offset")
    Flux<PromotionEntity> findPublic(String categorie, int offset, int limit);

    @Query("SELECT COUNT(*) " + PUBLIQUES)
    Mono<Long> countPublic(String categorie);
}
