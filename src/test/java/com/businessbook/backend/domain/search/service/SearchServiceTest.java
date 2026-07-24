package com.businessbook.backend.domain.search.service;

import com.businessbook.backend.adapter.out.persistence.contact.AddressR2dbcRepository;
import com.businessbook.backend.adapter.out.persistence.organization.AgencyR2dbcRepository;
import com.businessbook.backend.adapter.out.persistence.organization.OrganizationR2dbcRepository;
import com.businessbook.backend.adapter.out.search.document.OrganizationDocument;
import com.businessbook.backend.domain.search.port.in.SearchUseCase.SearchQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.core.ReactiveElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.query.Query;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SearchServiceTest {

    @Mock
    private ReactiveElasticsearchOperations elasticsearchOperations;
    @Mock
    private OrganizationR2dbcRepository organizationRepository;
    @Mock
    private com.businessbook.backend.adapter.out.persistence.category.OrganizationCategoryR2dbcRepository organizationCategoryRepository;
    @Mock
    private com.businessbook.backend.adapter.out.persistence.category.BusinessCategoryR2dbcRepository businessCategoryRepository;
    @Mock
    private AgencyR2dbcRepository agencyRepository;
    @Mock
    private AddressR2dbcRepository addressRepository;

    private SearchService searchService;

    @BeforeEach
    void setUp() {
        searchService = new SearchService(
                elasticsearchOperations,
                organizationRepository,
                organizationCategoryRepository,
                businessCategoryRepository,
                agencyRepository,
                addressRepository);
    }

    @Test
    void searchOrganizations_shouldReturnDocuments() {
        SearchQuery query = new SearchQuery(
                "test", null, null, null, null, null, null, 0, 10, null);

        OrganizationDocument doc = OrganizationDocument.builder()
                .id("1")
                .longName("Test Org")
                .build();

        SearchHit<OrganizationDocument> hit = mock(SearchHit.class);
        when(hit.getContent()).thenReturn(doc);

        when(elasticsearchOperations.search(any(Query.class), eq(OrganizationDocument.class)))
                .thenReturn(Flux.just(hit));

        StepVerifier.create(searchService.searchOrganizations(query))
                .expectNext(doc)
                .verifyComplete();
    }

    @Test
    void searchOrganizations_withFilters_shouldReturnDocuments() {
        // text, name, city, category, minRating, verifiedOnly, featured, page, size,
        // keywords
        SearchQuery query = new SearchQuery(
                null, null, "Paris", "restaurant", 4.5f, true, true, 0, 10, List.of("food"));

        OrganizationDocument doc = OrganizationDocument.builder()
                .id("2")
                .longName("Best Food")
                .city("Paris")
                .isVerified(true)
                .isFeatured(true)
                .build();

        SearchHit<OrganizationDocument> hit = mock(SearchHit.class);
        when(hit.getContent()).thenReturn(doc);

        when(elasticsearchOperations.search(any(Query.class), eq(OrganizationDocument.class)))
                .thenReturn(Flux.just(hit));

        StepVerifier.create(searchService.searchOrganizations(query))
                .expectNext(doc)
                .verifyComplete();
    }

    @Test
    void searchNearby_shouldReturnDocuments() {
        OrganizationDocument doc = OrganizationDocument.builder()
                .id("3")
                .longName("Nearby Org")
                .build();

        SearchHit<OrganizationDocument> hit = mock(SearchHit.class);
        when(hit.getContent()).thenReturn(doc);

        when(elasticsearchOperations.search(any(Query.class), eq(OrganizationDocument.class)))
                .thenReturn(Flux.just(hit));

        StepVerifier.create(searchService.searchNearby(4.0, 9.0, 10.0))
                .expectNext(doc)
                .verifyComplete();
    }
}
