package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.application.admin.AdminQueries;
import com.businessbook.backend.domain.category.model.BusinessCategory;
import com.businessbook.backend.domain.category.port.in.CategoryUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Tableau de bord et catégories de la plateforme Business Book.
 * Réservé aux porteurs de la permission kernel BUSINESSBOOK_PLATFORM_ADMIN ou
 * BUSINESSBOOK_PLATFORM_SUPER_ADMIN (voir AuthenticatedUser), attribuée côté kernel via
 * POST /api/administration/roles.
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('BUSINESSBOOK_PLATFORM_ADMIN') or hasRole('BUSINESSBOOK_PLATFORM_SUPER_ADMIN')")
@Tag(name = "Admin", description = "Administration endpoints")
public class AdminController {

    private final AdminQueries queries;
    private final CategoryUseCase categoryUseCase;

    @GetMapping("/dashboard/stats")
    @Operation(summary = "Get admin dashboard stats")
    public Mono<AdminQueries.Stats> getDashboardStats() {
        return queries.stats();
    }

    @GetMapping("/dashboard/signups")
    @Operation(summary = "Signups per day")
    public Flux<AdminQueries.Jour> getSignups(@RequestParam(defaultValue = "30") int days) {
        return queries.inscriptions(days);
    }

    @GetMapping("/dashboard/categories")
    @Operation(summary = "Organizations per category")
    public Flux<AdminQueries.Part> getCategoryDistribution() {
        return queries.repartitionCategories();
    }

    @GetMapping("/dashboard/cities")
    @Operation(summary = "Organizations per city")
    public Flux<AdminQueries.Part> getCityDistribution() {
        return queries.repartitionVilles();
    }

    @GetMapping("/categories")
    @Operation(summary = "List categories, inactive ones included")
    public Flux<BusinessCategory> getCategories() {
        return categoryUseCase.getAllCategoriesForAdmin();
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a category")
    public Mono<BusinessCategory> createCategory(@RequestBody BusinessCategory category) {
        category.setId(null);
        return categoryUseCase.createCategory(category);
    }

    @PutMapping("/categories/{id}")
    @Operation(summary = "Update a category")
    public Mono<BusinessCategory> updateCategory(@PathVariable UUID id, @RequestBody BusinessCategory category) {
        category.setId(id);
        return categoryUseCase.updateCategory(category);
    }

    @DeleteMapping("/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete an unused category")
    public Mono<Void> deleteCategory(@PathVariable UUID id) {
        return categoryUseCase.deleteCategory(id);
    }

    @PostMapping("/categories/sync-counts")
    @Operation(summary = "Recompute the number of organizations per category")
    public Mono<Void> syncCategoryCounts() {
        return categoryUseCase.syncCategoryCounts();
    }
}
