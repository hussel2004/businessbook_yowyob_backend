package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.CategoryResponse;
import com.businessbook.backend.adapter.in.web.dto.OrganizationResponse;
import com.businessbook.backend.domain.category.model.BusinessCategory;
import com.businessbook.backend.domain.category.port.in.CategoryUseCase;
import com.businessbook.backend.domain.category.port.out.OrganizationCategoryRepository;
import com.businessbook.backend.domain.organization.model.Organization;
import com.businessbook.backend.domain.organization.port.out.OrganizationRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
@Tag(name = "Categorization", description = "Business categories and taxonomy")
public class CategoryController {

    private final CategoryUseCase categoryUseCase;
    private final OrganizationCategoryRepository organizationCategoryRepository;
    private final OrganizationRepository organizationRepository;

    @GetMapping
    @Operation(summary = "List all categories", description = "Get a flat list or tree of business categories")
    public Flux<CategoryResponse> getAllCategories(
            @RequestParam(required = false, defaultValue = "false") boolean tree) {
        if (tree) {
            return categoryUseCase.getRootCategories()
                    .flatMap(this::enrichWithChildren);
        }
        return categoryUseCase.getAllCategories()
                .map(this::toResponse);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get category", description = "Get category by ID with its direct children")
    public Mono<CategoryResponse> getCategoryById(@PathVariable UUID id) {
        return categoryUseCase.getCategoryById(id)
                .flatMap(this::enrichWithChildren);
    }

    @GetMapping("/slug/{slug}")
    @Operation(summary = "Get category by slug", description = "Get category by its URI slug")
    public Mono<CategoryResponse> getCategoryBySlug(@PathVariable String slug) {
        return categoryUseCase.getCategoryBySlug(slug)
                .flatMap(this::enrichWithChildren);
    }

    @GetMapping("/{id}/organizations")
    @Operation(summary = "Get category organizations", description = "List organizations in a category")
    public Flux<OrganizationResponse> getCategoryOrganizations(@PathVariable UUID id) {
        return organizationCategoryRepository.findByCategoryId(id)
                .map(orgCat -> orgCat.getOrganizationId())
                .collectList()
                .flatMapMany(orgIds -> {
                    if (orgIds.isEmpty()) {
                        return Flux.empty();
                    }
                    return organizationRepository.findByIds(orgIds);
                })
                .map(this::toOrganizationResponse);
    }

    // --- Helpers ---

    private Mono<CategoryResponse> enrichWithChildren(BusinessCategory category) {
        return categoryUseCase.getChildren(category.getId())
                .map(this::toResponse)
                .collectList()
                .map(children -> toResponse(category, children));
    }

    private CategoryResponse toResponse(BusinessCategory category) {
        return toResponse(category, null);
    }

    private CategoryResponse toResponse(BusinessCategory category, List<CategoryResponse> children) {
        return new CategoryResponse(
                category.getId(),
                category.getParentId(),
                category.getCode(),
                category.getName(),
                category.getSlug(),
                category.getDescription(),
                category.getIcon(),
                category.getColor(),
                category.getImageUrl(),
                category.getLevel(),
                category.getOrganizationCount(),
                category.hasChildren(),
                children);
    }

    private OrganizationResponse toOrganizationResponse(Organization org) {
        return new OrganizationResponse(
                org.getId(),
                org.getOwnerId(),
                org.getCode(),
                org.getLongName(),
                org.getShortName(),
                org.getSlug(),
                org.getTagline(),
                org.getDescription(),
                org.getLogoUrl(),
                org.getLogoThumbnailUrl(),
                org.getCoverImageUrl(),
                org.getLegalForm(),
                org.getRegistrationNumber(),
                org.getTaxNumber(),
                org.getYearFounded(),
                org.getEmployeeCountRange(),
                org.getAnnualRevenueRange(),
                org.getCapital(),
                org.getWebsiteUrl(),
                org.getSpokenLanguages(),
                org.getAcceptedPaymentMethods(),
                org.getStatus(),
                org.getIsVerified(),
                org.getVerifiedAt(),
                org.getIsFeatured(),
                org.getFeaturedUntil(),
                org.getKeywords(),
                org.getCategoryIds() != null && !org.getCategoryIds().isEmpty() ? org.getCategoryIds().get(0) : null,
                org.getProfileCompletionPct(),
                org.getCreatedAt(),
                org.getUpdatedAt(),
                null // contacts
        );
    }
}
