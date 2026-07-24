package com.businessbook.backend.domain.organization.port.in;

import com.businessbook.backend.domain.organization.model.Organization;
import com.businessbook.backend.domain.search.model.SearchOrganizationCriteria;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface SearchOrganizationsUseCase {
    Flux<Organization> searchOrganizations(SearchOrganizationCriteria criteria);

    Mono<Long> countSearchOrganizations(SearchOrganizationCriteria criteria);
}
