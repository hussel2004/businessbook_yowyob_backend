package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.OrganizationResponse;
import com.businessbook.backend.adapter.in.web.dto.PageResponse;
import com.businessbook.backend.adapter.in.web.support.OrganizationPresenter;
import com.businessbook.backend.domain.analytics.port.in.AnalyticsUseCase;
import com.businessbook.backend.domain.organization.port.in.SearchOrganizationsUseCase;
import com.businessbook.backend.domain.search.model.SearchOrganizationCriteria;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/organizations")
@RequiredArgsConstructor
@Tag(name = "Search", description = "Advanced search endpoints")
public class OrganizationSearchController {

        private final SearchOrganizationsUseCase searchUseCase;
        private final AnalyticsUseCase analytics;
        private final OrganizationPresenter presenter;

        @GetMapping("/search")
        @Operation(summary = "Search organizations", description = "Search organizations by name, category, location, and proximity.")
        public Mono<PageResponse<OrganizationResponse>> search(
                        @RequestParam(required = false) String q,
                        @RequestParam(required = false) String category,
                        @RequestParam(required = false) String city,
                        @RequestParam(required = false) BigDecimal lat,
                        @RequestParam(required = false) BigDecimal lon,
                        @RequestParam(required = false) BigDecimal lng,
                        @RequestParam(required = false, defaultValue = "10.0") Double radius,
                        @RequestParam(required = false) Boolean verified,
                        @RequestParam(required = false) Boolean online,
                        @RequestParam(required = false) Boolean featured,
                        @RequestParam(required = false) String sort,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "20") int size) {

                BigDecimal longitude = lon != null ? lon : lng;

                SearchOrganizationCriteria criteria = SearchOrganizationCriteria.builder()
                                .query(q)
                                .categoryId(category)
                                .city(city)
                                .latitude(lat)
                                .longitude(longitude)
                                .radiusKm(radius)
                                .isVerified(verified)
                                .acceptsOrders(online)
                                .isFeatured(featured)
                                .sort(sort)
                                .page(Math.max(page, 0))
                                .size(Math.min(Math.max(size, 1), 100))
                                .build();

                return Mono.zip(presenter.present(searchUseCase.searchOrganizations(criteria)).collectList(),
                                searchUseCase.countSearchOrganizations(criteria))
                                .flatMap(resultat -> compterApparitions(criteria, resultat.getT1())
                                                .thenReturn(new PageResponse<>(resultat.getT1(), criteria.getPage(),
                                                                criteria.getSize(), resultat.getT2(),
                                                                (int) Math.ceil((double) resultat.getT2() / criteria.getSize()))));
        }

        /** Une liste parcourue sans critère n'est pas une recherche : elle ne compte pas dans l'audience. */
        private Mono<Void> compterApparitions(SearchOrganizationCriteria criteria, List<OrganizationResponse> resultats) {
                boolean recherche = StringUtils.hasText(criteria.getQuery()) || StringUtils.hasText(criteria.getCity())
                                || StringUtils.hasText(criteria.getCategoryId()) || criteria.hasLocation();
                return recherche ? analytics.countSearchAppearances(resultats.stream().map(OrganizationResponse::id).toList())
                                : Mono.empty();
        }
}
