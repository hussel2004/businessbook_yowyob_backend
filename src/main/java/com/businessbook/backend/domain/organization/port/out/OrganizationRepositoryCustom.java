package com.businessbook.backend.domain.organization.port.out;

import com.businessbook.backend.domain.organization.model.Organization;
import com.businessbook.backend.domain.search.model.SearchOrganizationCriteria;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface OrganizationRepositoryCustom {
    Flux<Organization> search(SearchOrganizationCriteria criteria);

    Mono<Long> countSearch(SearchOrganizationCriteria criteria);

    /** Entreprises visibles qui partagent une catégorie avec celle-ci. */
    Flux<Organization> findSimilar(UUID organizationId, int limit);

    /** Noms d'entreprises visibles contenant le texte saisi. */
    Flux<String> suggestNames(String debut, int limit);
}
