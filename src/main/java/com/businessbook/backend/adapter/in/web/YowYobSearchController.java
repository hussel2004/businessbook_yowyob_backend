package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.SearchDocumentDTO;
import com.businessbook.backend.adapter.in.web.dto.SearchDocumentPageResponse;
import com.businessbook.backend.domain.organization.model.Organization;
import com.businessbook.backend.domain.organization.port.out.OrganizationRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * YowYob Search Integration Controller
 * Exposes organization data in a standardized format for the YowYob crawler
 * service.
 * 
 * Specification: communication.service_yowyob.tex
 * 
 * Security: Currently using public access for testing.
 * TODO: Implement API key-based authentication for production:
 * - Add X-API-Key header validation
 * - Create dedicated service account in auth system
 * - Add rate limiting per API key
 */
@RestController
@RequestMapping("/api/businessbook/search")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "YowYob Search Integration", description = "Endpoints for YowYob centralized search crawler")
public class YowYobSearchController {

    private final OrganizationRepository organizationRepository;

    private static final int DEFAULT_PAGE = 1;
    private static final int DEFAULT_SIZE = 100;
    private static final int MAX_SIZE = 500;

    /**
     * Get searchable documents for YowYob crawler.
     * Supports incremental synchronization via 'since' parameter.
     * 
     * @param since Optional timestamp for incremental sync (ISO-8601 format)
     * @param page  Page number (1-indexed, default: 1)
     * @param size  Items per page (default: 100, max: 500)
     * @return Paginated response with searchable documents
     */
    @GetMapping("/documents")
    @Operation(summary = "Get searchable documents", description = "Retrieve organization data in standardized format for YowYob Search indexing. "
            +
            "Supports incremental synchronization by filtering on updatedAt timestamp.")
    public Mono<SearchDocumentPageResponse> getSearchDocuments(
            @Parameter(description = "Filter by last update time (ISO-8601)", example = "2026-02-09T10:00:00Z") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant since,

            @Parameter(description = "Page number (1-indexed)", example = "1") @RequestParam(defaultValue = "1") int page,

            @Parameter(description = "Items per page (max: 500)", example = "100") @RequestParam(defaultValue = "100") int size) {

        // Validate and normalize pagination parameters
        int normalizedPage = Math.max(1, page);
        int normalizedSize = Math.min(Math.max(1, size), MAX_SIZE);
        int offset = (normalizedPage - 1) * normalizedSize;

        log.info("YowYob Search request: page={}, size={}, since={}", normalizedPage, normalizedSize, since);

        // Fetch all organizations (with optional time filter)
        return organizationRepository.findAll()
                .filter(org -> since == null || (org.getUpdatedAt() != null && org.getUpdatedAt().isAfter(since)))
                .filter(Organization::isActive) // Only return active organizations
                .collectList()
                .map(allOrganizations -> {
                    long totalElements = allOrganizations.size();
                    int totalPages = (int) Math.ceil((double) totalElements / normalizedSize);

                    // Apply pagination
                    List<Organization> pagedOrganizations = allOrganizations.stream()
                            .skip(offset)
                            .limit(normalizedSize)
                            .toList();

                    // Map to search documents
                    List<SearchDocumentDTO> documents = pagedOrganizations.stream()
                            .map(this::mapToSearchDocument)
                            .collect(Collectors.toList());

                    log.info("Returning {} documents (page {} of {}, total: {})",
                            documents.size(), normalizedPage, totalPages, totalElements);

                    // Build response
                    return SearchDocumentPageResponse.builder()
                            .service("businessbook")
                            .timestamp(Instant.now())
                            .pagination(SearchDocumentPageResponse.PaginationInfo.builder()
                                    .page(normalizedPage)
                                    .size(normalizedSize)
                                    .totalPages(totalPages)
                                    .totalElements(totalElements)
                                    .build())
                            .documents(documents)
                            .build();
                });
    }

    /**
     * Map Organization domain model to standardized SearchDocumentDTO
     */
    private SearchDocumentDTO mapToSearchDocument(Organization org) {
        // Build content metadata
        Map<String, Object> content = new HashMap<>();
        content.put("code", org.getCode());
        content.put("shortName", org.getShortName());
        content.put("tagline", org.getTagline());
        content.put("slug", org.getSlug());
        content.put("isVerified", org.getIsVerified());
        content.put("isFeatured", org.getIsFeatured());
        content.put("status", org.getStatus());

        // Add optional fields if present
        if (org.getWebsiteUrl() != null) {
            content.put("websiteUrl", org.getWebsiteUrl());
        }
        if (org.getLogoUrl() != null) {
            content.put("logoUrl", org.getLogoUrl());
        }
        if (org.getCategoryIds() != null && !org.getCategoryIds().isEmpty()) {
            content.put("categoryIds", org.getCategoryIds());
        }
        if (org.getYearFounded() != null) {
            content.put("yearFounded", org.getYearFounded());
        }
        if (org.getEmployeeCountRange() != null) {
            content.put("employeeCountRange", org.getEmployeeCountRange());
        }

        // Build tags from keywords and categories
        List<String> tags = new ArrayList<>();
        if (org.getKeywords() != null && !org.getKeywords().isEmpty()) {
            tags.addAll(Arrays.asList(org.getKeywords().split("[,;]")));
        }
        if (org.getCategories() != null) {
            tags.addAll(org.getCategories());
        }
        tags.add("organization");
        tags.add("business");
        if (org.getIsVerified() != null && org.getIsVerified()) {
            tags.add("verified");
        }

        // Build description
        String description = org.getDescription() != null ? org.getDescription()
                : (org.getTagline() != null ? org.getTagline() : org.getLongName());

        return SearchDocumentDTO.builder()
                .id("org_" + org.getId().toString())
                .entity("Organization")
                .title(org.getLongName())
                .description(description)
                .content(content)
                .tags(tags.stream()
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .distinct()
                        .collect(Collectors.toList()))
                .createdAt(org.getCreatedAt())
                .updatedAt(org.getUpdatedAt())
                .build();
    }
}
