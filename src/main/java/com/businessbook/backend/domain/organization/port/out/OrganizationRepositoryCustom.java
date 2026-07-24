package com.businessbook.backend.domain.organization.port.out;

import com.businessbook.backend.adapter.out.search.document.OrganizationDocument;
import com.businessbook.backend.domain.organization.model.Organization;
import com.businessbook.backend.domain.search.model.SearchOrganizationCriteria;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface OrganizationRepositoryCustom {
    Flux<Organization> search(SearchOrganizationCriteria criteria);

    Mono<Long> countSearch(SearchOrganizationCriteria criteria);
}
