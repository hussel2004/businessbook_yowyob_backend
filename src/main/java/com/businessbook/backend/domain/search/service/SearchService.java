package com.businessbook.backend.domain.search.service;

import com.businessbook.backend.adapter.out.persistence.organization.OrganizationEntity;
import com.businessbook.backend.adapter.out.persistence.organization.OrganizationR2dbcRepository;
import com.businessbook.backend.adapter.out.search.document.OrganizationDocument;
import com.businessbook.backend.domain.search.port.in.SearchUseCase;
import com.businessbook.backend.adapter.out.persistence.contact.AddressEntity;
import org.springframework.data.elasticsearch.core.geo.GeoPoint;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.ReactiveElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.query.Criteria;
import org.springframework.data.elasticsearch.core.query.CriteriaQuery;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class SearchService implements SearchUseCase {

    private final ReactiveElasticsearchOperations elasticsearchOperations;
    private final OrganizationR2dbcRepository organizationRepository;
    private final com.businessbook.backend.adapter.out.persistence.category.OrganizationCategoryR2dbcRepository organizationCategoryRepository;
    private final com.businessbook.backend.adapter.out.persistence.category.BusinessCategoryR2dbcRepository businessCategoryRepository;
    private final com.businessbook.backend.adapter.out.persistence.organization.AgencyR2dbcRepository agencyRepository;
    private final com.businessbook.backend.adapter.out.persistence.contact.AddressR2dbcRepository addressRepository;

    @Override
    public Flux<OrganizationDocument> searchOrganizations(SearchQuery query) {
        try {
            Criteria criteria = new Criteria();
            boolean hasCriteria = false;

            if (query.text() != null && !query.text().isEmpty()) {
                criteria = criteria.and(new Criteria("name").contains(query.text())
                        .or(new Criteria("name.keyword").expression("(?i)" + query.text() + ".*"))
                        .or(new Criteria("description").contains(query.text()))
                        .or(new Criteria("services.name").contains(query.text())));
                hasCriteria = true;
            }

            if (query.city() != null && !query.city().isEmpty()) {
                criteria = criteria.and("city").contains(query.city());
                hasCriteria = true;
            }

            if (query.name() != null && !query.name().isEmpty()) {
                criteria = criteria.and("name.keyword").expression("(?i)" + query.name() + ".*");
                hasCriteria = true;
            }

            if (query.keywords() != null && !query.keywords().isEmpty()) {
                for (String keyword : query.keywords()) {
                    criteria = criteria.and(new Criteria("name").contains(keyword)
                            .or(new Criteria("description").contains(keyword))
                            .or(new Criteria("services.name").contains(keyword))
                            .or(new Criteria("categories").contains(keyword)));
                }
                hasCriteria = true;
            }

            if (query.category() != null && !query.category().isEmpty()) {
                criteria = criteria.and("categories").is(query.category());
                hasCriteria = true;
            }

            if (query.minRating() != null) {
                criteria = criteria.and("rating").greaterThanEqual(query.minRating());
                hasCriteria = true;
            }

            if (query.verifiedOnly() != null && query.verifiedOnly()) {
                criteria = criteria.and("isVerified").is(true);
                hasCriteria = true;
            }

            if (query.featured() != null && query.featured()) {
                criteria = criteria.and("isFeatured").is(true);
                hasCriteria = true;
            }

            if (!hasCriteria) {
                criteria = new Criteria("id").exists();
            }

            PageRequest pageable = PageRequest.of(query.page(), query.size());
            CriteriaQuery criteriaQuery = new CriteriaQuery(criteria, pageable);

            return elasticsearchOperations.search(criteriaQuery, OrganizationDocument.class)
                    .map(SearchHit::getContent)
                    .onErrorResume(e -> {
                        log.error("Elasticsearch search failed: {}", e.getMessage());
                        return Flux.empty();
                    });
        } catch (Exception e) {
            log.error("Error building search query: {}", e.getMessage());
            return Flux.empty();
        }
    }

    @Override
    public Flux<OrganizationDocument> searchNearby(Double lat, Double lon, Double distanceKm) {
        if (lat == null || lon == null) {
            return Flux.empty();
        }

        try {
            Criteria criteria = new Criteria("location").within(new GeoPoint(lat, lon), distanceKm + "km");
            PageRequest pageable = PageRequest.of(0, 50);

            CriteriaQuery query = new CriteriaQuery(criteria, pageable);

            return elasticsearchOperations.search(query, OrganizationDocument.class)
                    .map(SearchHit::getContent)
                    .onErrorResume(e -> {
                        log.error("Geo search failed: {}", e.getMessage());
                        return Flux.empty();
                    });
        } catch (Exception e) {
            log.error("Error building geo query: {}", e.getMessage());
            return Flux.empty();
        }
    }

    @Override
    public Flux<String> getSuggestions(String text) {
        try {
            Criteria criteria = new Criteria("name.keyword").expression("(?i)" + text + ".*");
            CriteriaQuery query = new CriteriaQuery(criteria, PageRequest.of(0, 5));

            return elasticsearchOperations.search(query, OrganizationDocument.class)
                    .map(hit -> hit.getContent().getLongName())
                    .onErrorResume(e -> {
                        log.warn("Elasticsearch search failed for suggestions: {}", e.getMessage());
                        return Flux.empty();
                    });
        } catch (Exception e) {
            log.warn("Error building suggestion query: {}", e.getMessage());
            return Flux.empty();
        }
    }

    @Override
    public Flux<OrganizationDocument> findSimilarOrganizations(java.util.UUID organizationId, int limit) {
        return organizationRepository.findById(organizationId)
                .flatMapMany(org -> {
                    String keywords = org.getKeywords();
                    String name = org.getLongName();

                    try {
                        if (keywords == null || keywords.isEmpty()) {
                            return Flux.empty();
                        }

                        String[] keywordList = keywords.split(",");
                        Criteria criteria = new Criteria();
                        boolean first = true;

                        for (String k : keywordList) {
                            String clean = k.trim();
                            if (!clean.isEmpty()) {
                                if (first) {
                                    criteria = new Criteria("name").contains(clean)
                                            .or(new Criteria("description").contains(clean))
                                            .or(new Criteria("categories").contains(clean))
                                            .or(new Criteria("keywords").contains(clean));
                                    first = false;
                                } else {
                                    criteria = criteria.or(new Criteria("name").contains(clean))
                                            .or(new Criteria("description").contains(clean))
                                            .or(new Criteria("categories").contains(clean))
                                            .or(new Criteria("keywords").contains(clean));
                                }
                            }
                        }

                        if (first) {
                            return Flux.empty();
                        }

                        criteria = criteria.and("id").not().is(organizationId.toString());

                        CriteriaQuery query = new CriteriaQuery(criteria, PageRequest.of(0, limit));

                        return elasticsearchOperations.search(query, OrganizationDocument.class)
                                .map(SearchHit::getContent)
                                .onErrorResume(e -> {
                                    log.error("Error searching similar organizations: {}", e.getMessage());
                                    return Flux.empty();
                                });
                    } catch (Exception e) {
                        log.error("Unexpected error in findSimilarOrganizations: {}", e.getMessage(), e);
                        return Flux.empty();
                    }
                });
    }

    @Override
    public Mono<Long> reindexAllOrganizations() {
        log.info("Starting reindex of all organizations...");

        return organizationRepository.findAll()
                .filter(org -> org.getDeletedAt() == null)
                .flatMap(this::mapToDocument)
                .flatMap(doc -> elasticsearchOperations.save(doc)
                        .doOnSuccess(saved -> log.debug("Indexed organization: {}", saved.getId()))
                        .onErrorResume(e -> {
                            log.error("Failed to index organization {}: {}", doc.getId(), e.getMessage());
                            return Mono.empty();
                        }))
                .count()
                .doOnSuccess(count -> log.info("Reindexing completed. Total organizations indexed: {}", count));
    }

    private Mono<OrganizationDocument> mapToDocument(OrganizationEntity entity) {
        Mono<List<String>> categoriesMono = organizationCategoryRepository
                .findByOrganizationIdOrderByDisplayOrderAsc(entity.getId())
                .map(orgCat -> orgCat.getCategoryId())
                .flatMap(businessCategoryRepository::findById)
                .map(cat -> cat.getSlug())
                .collectList();

        Mono<AddressEntity> addressMono = agencyRepository.findByOrganizationIdAndIsHeadquartersTrue(entity.getId())
                .flatMap(agency -> addressRepository.findByAddressableTypeAndAddressableIdAndIsDefaultTrue("agency",
                        agency.getId()))
                .switchIfEmpty(Mono.empty());

        return Mono.zip(categoriesMono, addressMono.map(Optional::of).defaultIfEmpty(Optional.empty()))
                .map(tuple -> {
                    var categories = tuple.getT1();
                    var addressOpt = tuple.getT2();

                    String city = "";
                    String neighborhood = "";
                    GeoPoint location = null;

                    if (addressOpt.isPresent()) {
                        AddressEntity addr = addressOpt.get();
                        city = addr.getCity();
                        neighborhood = addr.getNeighborhood();
                        if (addr.getLatitude() != null && addr.getLongitude() != null) {
                            location = new GeoPoint(addr.getLatitude().doubleValue(),
                                    addr.getLongitude().doubleValue());
                        }
                    }

                    return OrganizationDocument.builder()
                            .id(entity.getId().toString())
                            .longName(entity.getLongName())
                            .shortName(entity.getShortName())
                            .slug(entity.getSlug())
                            .description(entity.getDescription())
                            .tagline(entity.getTagline())
                            .logoUrl(entity.getLogoThumbnailUrl() != null ? entity.getLogoThumbnailUrl()
                                    : entity.getLogoUrl())
                            .categories(categories)
                            .keywords(entity.getKeywords())
                            .city(city)
                            .neighborhood(neighborhood)
                            .location(location)
                            .rating(null)
                            .isVerified(entity.getIsVerified())
                            .isFeatured(entity.getIsFeatured())
                            .services(List.of())
                            .build();
                });
    }
}
