package com.businessbook.backend.domain.category.port.out;

import com.businessbook.backend.domain.category.model.BusinessCategory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Port interface for business category persistence.
 */
public interface CategoryRepository {

    Mono<BusinessCategory> findById(UUID id);

    Mono<BusinessCategory> findBySlug(String slug);

    Mono<BusinessCategory> findByCode(String code);

    Flux<BusinessCategory> findAll();

    Flux<BusinessCategory> findByParentId(UUID parentId);

    Flux<BusinessCategory> findRootCategories();

    Flux<BusinessCategory> findFeatured();

    Flux<BusinessCategory> findActive();

    Mono<BusinessCategory> save(BusinessCategory category);

    Mono<Void> delete(UUID id);

    Mono<Void> incrementOrganizationCount(UUID categoryId);

    Mono<Void> decrementOrganizationCount(UUID categoryId);
}
