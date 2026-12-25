package com.businessbook.backend.adapter.in.web.support;

import com.businessbook.backend.adapter.in.web.dto.PromotionResponse;
import com.businessbook.backend.domain.organization.model.Organization;
import com.businessbook.backend.domain.organization.port.out.OrganizationRepository;
import com.businessbook.backend.domain.promotion.model.Promotion;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.stream.Collectors;

/** Une promotion s'affiche toujours avec l'entreprise qui la propose. */
@Component
@RequiredArgsConstructor
public class PromotionPresenter {

    private final OrganizationRepository organizationRepository;

    public Mono<PromotionResponse> present(Promotion promotion) {
        return present(List.of(promotion)).next();
    }

    public Flux<PromotionResponse> present(Flux<Promotion> promotions) {
        return promotions.collectList().flatMapMany(this::present);
    }

    private Flux<PromotionResponse> present(List<Promotion> promotions) {
        if (promotions.isEmpty()) {
            return Flux.empty();
        }
        return organizationRepository
                .findByIds(promotions.stream().map(Promotion::getOrganizationId).collect(Collectors.toSet()))
                .collectMap(Organization::getId)
                .flatMapIterable(entreprises -> promotions.stream()
                        .map(p -> toResponse(p, entreprises.get(p.getOrganizationId())))
                        .toList());
    }

    private static PromotionResponse toResponse(Promotion promotion, Organization organization) {
        return PromotionResponse.builder()
                .id(promotion.getId())
                .organizationId(promotion.getOrganizationId())
                .organizationName(organization == null ? null : organization.getLongName())
                .organizationSlug(organization == null ? null : organization.getSlug())
                .organizationLogo(organization == null ? null : organization.getLogoUrl())
                .agencyId(promotion.getAgencyId())
                .title(promotion.getTitle())
                .description(promotion.getDescription())
                .promoType(promotion.getPromoType())
                .discountType(promotion.getDiscountType())
                .discountValue(promotion.getDiscountValue())
                .promoCode(promotion.getPromoCode())
                .imageUrl(promotion.getImageUrl())
                .termsConditions(promotion.getTermsConditions())
                .startDate(promotion.getStartDate())
                .endDate(promotion.getEndDate())
                .maxUses(promotion.getMaxUses())
                .currentUses(promotion.getCurrentUses())
                .status(promotion.getStatus())
                .isFeatured(promotion.getIsFeatured())
                .isRedeemable(promotion.canRedeem())
                .viewsCount(promotion.getViewsCount())
                .savesCount(promotion.getSavesCount())
                .createdAt(promotion.getCreatedAt())
                .updatedAt(promotion.getUpdatedAt())
                .build();
    }
}
