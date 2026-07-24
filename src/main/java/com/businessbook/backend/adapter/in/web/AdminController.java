package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.AdminUser;
import com.businessbook.backend.adapter.in.web.dto.PageResponse;
import com.businessbook.backend.domain.category.model.BusinessCategory;
import com.businessbook.backend.domain.category.port.in.CategoryUseCase;
import com.businessbook.backend.domain.verification.port.in.VerificationUseCase;
import com.businessbook.backend.domain.organization.model.Organization;
import com.businessbook.backend.domain.organization.port.in.GetOrganizationUseCase;
import com.businessbook.backend.domain.organization.port.in.UpdateOrganizationUseCase;
import com.businessbook.backend.domain.user.model.User;
import com.businessbook.backend.domain.user.port.in.UserUseCase;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Endpoints d'administration de la plateforme BusinessBook.
 * Réservés aux utilisateurs porteurs de la permission kernel BUSINESSBOOK_PLATFORM_ADMIN ou
 * BUSINESSBOOK_PLATFORM_SUPER_ADMIN (voir AuthenticatedUser). Cette permission est provisionnée
 * côté kernel via POST /api/administration/roles, pas gérée localement.
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('BUSINESSBOOK_PLATFORM_ADMIN') or hasRole('BUSINESSBOOK_PLATFORM_SUPER_ADMIN')")
@Tag(name = "Admin", description = "Administration endpoints")
public class AdminController {

    private final UserUseCase userUseCase;
    private final com.businessbook.backend.domain.organization.port.in.GetOrganizationUseCase getOrganizationUseCase;
    private final com.businessbook.backend.domain.organization.port.in.UpdateOrganizationUseCase updateOrganizationUseCase;
    private final CategoryUseCase categoryUseCase;
    private final VerificationUseCase verificationUseCase;
    private final com.businessbook.backend.domain.actor.port.out.ActorRepository actorRepository;
    private final com.businessbook.backend.domain.user.port.out.UserRepository userRepository; // Direct access for
                                                                                               // specialized queries if
                                                                                               // needed, or use UseCase

    // ==================== Dashboard ====================

    @GetMapping("/dashboard/stats")
    @Operation(summary = "Get admin dashboard stats")
    public Mono<AdminDashboardStats> getDashboardStats() {
        return Mono.zip(
                userUseCase.findAll().collectList(),
                getOrganizationUseCase.getAll().collectList(),
                verificationUseCase.countPendingDocuments(),
                Mono.just(0L)).map(
                        tuple -> {
                            List<User> users = tuple.getT1();
                            List<Organization> orgs = tuple.getT2();
                            Long pendingVerifications = tuple.getT3();
                            Long pendingReports = tuple.getT4();

                            long verifiedOrgs = orgs.stream().filter(o -> Boolean.TRUE.equals(o.getIsVerified()))
                                    .count();

                            // Simple calculation for "this month" - roughly/mocked for now as we don't have
                            // date filtering in repo easily yet
                            // In real app, use repository countByCreatedAtAfter
                            Instant startOfMonth = Instant.now().minus(java.time.Duration.ofDays(30));
                            long newUsers = users.stream()
                                    .filter(u -> u.getCreatedAt() != null && u.getCreatedAt().isAfter(startOfMonth))
                                    .count();
                            long newOrgs = orgs.stream()
                                    .filter(o -> o.getCreatedAt() != null && o.getCreatedAt().isAfter(startOfMonth))
                                    .count();

                            return AdminDashboardStats.builder()
                                    .totalUsers((long) users.size())
                                    .totalOrganizations((long) orgs.size())
                                    .verifiedOrganizations(verifiedOrgs)
                                    .pendingVerifications(pendingVerifications)
                                    .pendingReports(pendingReports)
                                    .activeUsers((long) users.size())
                                    .revenue(0.0)
                                    .newUsersThisMonth(newUsers)
                                    .newOrgsThisMonth(newOrgs)
                                    .totalReviews(0L) // Mock
                                    .activePromotions(0L) // Mock
                                    .build();
                        });
    }

    // ==================== Users ====================

    @GetMapping("/users")
    @Operation(summary = "Get users (admin)")
    public Mono<PageResponse<AdminUser>> getUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return userUseCase.findAll()
                .filter(u -> {
                    boolean matchSearch = search == null || search.isEmpty() ||
                            (u.getEmail() != null && u.getEmail().toLowerCase().contains(search.toLowerCase()));
                    // Role filtering not implemented in User model directly yet, assuming all are
                    // USER for MVP unless logic added
                    boolean matchRole = role == null || role.equals("ALL") || role.isEmpty();
                    return matchSearch && matchRole;
                })
                .collectList()
                .flatMap(list -> {
                    // Enrich with roles
                    // For each user, fetch their primary role (no organizationId)
                    return Flux.fromIterable(list)
                            .flatMap(user -> Mono.zip(
                                    getRoleForUser(user).defaultIfEmpty("visitor"),
                                    getOrganizationUseCase.countByOwnerId(user.getId()).defaultIfEmpty(0L))
                                    .map(tuple -> toAdminUser(user, tuple.getT1(), tuple.getT2().intValue())))
                            .collectList()
                            .map(content -> {
                                int total = content.size();
                                // Pagination on in-memory list (not ideal for large datasets but sufficient for
                                // MVP with role enrichment)
                                int start = Math.min(page * size, total);
                                int end = Math.min(start + size, total);
                                List<AdminUser> pageContent = content.subList(start, end);
                                return new PageResponse<AdminUser>(pageContent, page, size, (long) total,
                                        (total + size - 1) / size);
                            });
                });
    }

    /**
     * Étiquette de rôle affichée pour un utilisateur listé dans le panel admin.
     * Ne détermine PAS l'accès au panel lui-même (voir @PreAuthorize sur la classe) — c'est un
     * libellé informatif dérivé de accountType, faute d'un endpoint kernel exposant en masse les
     * rôles/permissions d'une liste d'utilisateurs sans appel individuel par utilisateur.
     */
    private Mono<String> getRoleForUser(User user) {
        if (user.getAccountType() == com.businessbook.backend.domain.user.model.AccountType.BUSINESS) {
            return Mono.just("BUSINESS_OWNER");
        }
        return Mono.just("VISITOR");
    }

    @DeleteMapping("/users/{id}")
    @Operation(summary = "Delete user")
    public Mono<Void> deleteUser(@PathVariable UUID id) {
        return userUseCase.delete(id);
    }

    @PostMapping("/users/{id}/suspend")
    @Operation(summary = "Suspend user")
    public Mono<AdminUser> suspendUser(@PathVariable UUID id, @RequestBody SuspendRequest request) {
        return userUseCase.suspend(id, request.getReason())
                .flatMap(user -> Mono.zip(
                        getRoleForUser(user).defaultIfEmpty("visitor"),
                        getOrganizationUseCase.countByOwnerId(user.getId()).defaultIfEmpty(0L))
                        .map(tuple -> toAdminUser(user, tuple.getT1(), tuple.getT2().intValue())));
    }

    @PostMapping("/users/{id}/reactivate") // maps to reactivateUser in frontend (or check frontend call)
    // Frontend calls: reactivateUser(id) -> POST /users/{id}/reactivate ?
    // Check admin.ts: export async function reactivateUser(id: string) { return
    // apiClient.post(`/admin/users/${id}/reactivate`); }
    // Yes.
    @Operation(summary = "Reactivate user")
    public Mono<AdminUser> reactivateUser(@PathVariable UUID id) {
        // userUseCase.unsuspend? or reactivate?
        // logic says unsuspend (clears suspension). reactivate sets isActive=true.
        // Frontend "Reactiver compte" used reactivateUser.
        // logic should probably do both or depends.
        // I'll call unsuspend for now as that's what I added for 'Suspendre'.
        return userUseCase.unsuspend(id)
                .flatMap(user -> Mono.zip(
                        getRoleForUser(user).defaultIfEmpty("visitor"),
                        getOrganizationUseCase.countByOwnerId(user.getId()).defaultIfEmpty(0L))
                        .map(tuple -> toAdminUser(user, tuple.getT1(), tuple.getT2().intValue())));
    }

    @PostMapping("/users/{id}/verify-email")
    @Operation(summary = "Manually verify user email")
    public Mono<AdminUser> verifyUserEmail(@PathVariable UUID id) {
        return userUseCase.verifyEmail(id)
                .flatMap(user -> Mono.zip(
                        getRoleForUser(user).defaultIfEmpty("visitor"),
                        getOrganizationUseCase.countByOwnerId(user.getId()).defaultIfEmpty(0L))
                        .map(tuple -> toAdminUser(user, tuple.getT1(), tuple.getT2().intValue())));
    }

    // ==================== Organizations ====================

    @GetMapping("/organizations")
    @Operation(summary = "Get organizations (admin)")
    public Mono<PageResponse<com.businessbook.backend.adapter.in.web.dto.AdminOrganization>> getOrganizations(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return getOrganizationUseCase.getAll()
                .filter(o -> {
                    boolean matchSearch = search == null || search.isEmpty() ||
                            (o.getLongName() != null && o.getLongName().toLowerCase().contains(search.toLowerCase()));
                    boolean matchStatus = status == null || status.equals("ALL") || status.isEmpty() ||
                            (o.getStatus() != null && o.getStatus().equalsIgnoreCase(status));
                    return matchSearch && matchStatus;
                })
                .collectList()
                .flatMap(list -> {
                    // Enrich with Owner Info
                    return Flux.fromIterable(list)
                            .flatMap(org -> {
                                Mono<String> ownerNameMono = actorRepository.findByUserId(org.getOwnerId())
                                        .map(actor -> actor.getDisplayName() != null ? actor.getDisplayName()
                                                : (actor.getFirstName() + " " + actor.getLastName()))
                                        .defaultIfEmpty("Unknown Owner");

                                Mono<String> ownerEmailMono = userRepository.findById(org.getOwnerId())
                                        .map(User::getEmail)
                                        .defaultIfEmpty("unknown@email.com");

                                return Mono.zip(ownerNameMono, ownerEmailMono)
                                        .map(tuple -> {
                                            String ownerName = tuple.getT1();
                                            String ownerEmail = tuple.getT2();

                                            // Manual mapper since MapStruct isn't set up for this specific DTO
                                            com.businessbook.backend.adapter.in.web.dto.AdminOrganization adminOrg = com.businessbook.backend.adapter.in.web.dto.AdminOrganization
                                                    .builder()
                                                    .id(org.getId())
                                                    .ownerId(org.getOwnerId())
                                                    .code(org.getCode())
                                                    .longName(org.getLongName())
                                                    .slug(org.getSlug())
                                                    .logoUrl(org.getLogoUrl())
                                                    .status(org.getStatus())
                                                    .isVerified(org.getIsVerified())
                                                    .verifiedAt(org.getVerifiedAt())
                                                    .isFeatured(org.getIsFeatured())
                                                    .featuredUntil(org.getFeaturedUntil())
                                                    .createdAt(org.getCreatedAt())
                                                    // Enrichment
                                                    .ownerName(ownerName)
                                                    .ownerEmail(ownerEmail)
                                                    .reviewCount(0) // TODO: Real count
                                                    .averageRating(0.0) // TODO: Real rating
                                                    .viewsThisMonth(0) // TODO: Real views
                                                    .build();
                                            return adminOrg;
                                        });
                            })
                            .collectList();
                })
                .map(list -> {
                    int total = list.size();
                    int start = Math.min(page * size, total);
                    int end = Math.min(start + size, total);
                    List<com.businessbook.backend.adapter.in.web.dto.AdminOrganization> content = list.subList(start,
                            end);
                    return new PageResponse<>(content, page, size, (long) total, (total + size - 1) / size);
                });
    }

    @PostMapping("/organizations/{id}/suspend")
    @Operation(summary = "Suspend organization")
    public Mono<Organization> suspendOrganization(@PathVariable UUID id, @RequestBody SuspendRequest request) {
        return updateOrganizationUseCase.updateStatus(id, "suspended");
    }

    @PostMapping("/organizations/{id}/verify") // Quick verify
    @Operation(summary = "Verify organization")
    public Mono<Organization> verifyOrganization(@PathVariable UUID id) {
        return updateOrganizationUseCase.verify(id);
    }

    @DeleteMapping("/organizations/{id}/verify") // Unverify
    @Operation(summary = "Unverify organization")
    public Mono<Organization> unverifyOrganization(@PathVariable UUID id) {
        return updateOrganizationUseCase.unverify(id);
    }

    // ==================== Categories ====================
    // Frontend admin.ts: createCategory(data) -> POST /admin/categories
    @GetMapping("/categories")
    public Mono<List<BusinessCategory>> getAdminCategories() {
        return categoryUseCase.getAllCategories().collectList();
    }

    @PostMapping("/categories")
    public Mono<BusinessCategory> createCategory(@RequestBody BusinessCategory category) {
        return categoryUseCase.createCategory(category);
    }

    @PutMapping("/categories/{id}")
    public Mono<BusinessCategory> updateCategory(@PathVariable UUID id, @RequestBody BusinessCategory category) {
        category.setId(id);
        return categoryUseCase.updateCategory(category);
    }

    @DeleteMapping("/categories/{id}")
    public Mono<Void> deleteCategory(@PathVariable UUID id) {
        return categoryUseCase.deleteCategory(id);
    }

    @PostMapping("/categories/sync-counts")
    @Operation(summary = "Sync category counts", description = "Recalculate and update organization counts for all categories")
    public Mono<Void> syncCategoryCounts() {
        return categoryUseCase.syncCategoryCounts();
    }

    // ==================== Reports (Stub) ====================

    @GetMapping("/reports")
    public Mono<PageResponse<Object>> getReports() {
        return Mono.just(new PageResponse<>(Collections.emptyList(), 0, 10, 0L, 0));
    }

    // ==================== Helpers & DTOs ====================

    private AdminUser toAdminUser(User user, String role, int orgCount) {
        return AdminUser.builder()
                .id(user.getId())
                .email(user.getEmail())
                .name(user.getEmail()) // placeholder if missing name
                .role(role != null ? role.toUpperCase() : "VISITOR")
                .isActive(Boolean.TRUE.equals(user.getIsActive()))
                .isSuspended(Boolean.TRUE.equals(user.getIsSuspended()))
                .emailVerified(user.isEmailVerified())
                .createdAt(user.getCreatedAt())
                .lastLoginAt(user.getLastLoginAt())
                .organizationCount(orgCount)
                .reviewCount(0) // TODO: Fetch from reviewRepository
                .build();
    }

    @Data
    @Builder
    public static class AdminDashboardStats {
        private Long totalUsers;
        private Long totalOrganizations;
        private Long verifiedOrganizations;
        private Long pendingVerifications;
        private Long pendingReports;
        private Long activeUsers;
        private Double revenue;
        private Long newUsersThisMonth;
        private Long newOrgsThisMonth;
        private Long totalReviews;
        private Long activePromotions;
    }

    // ==================== Dashboard Charts ====================

    @GetMapping("/dashboard/signups")
    @Operation(summary = "Get signups chart data")
    public Mono<List<ChartDataPoint>> getSignupsChartData(@RequestParam(defaultValue = "30") int days) {
        // Mock data for now, implementing real aggregation is complex with R2DBC
        // without custom queries
        // Ideally: group by trunc(created_at)
        return Mono.just(List.of(
                ChartDataPoint.builder().date("2024-01-01").value(5).label("Jan 1").build(),
                ChartDataPoint.builder().date("2024-01-02").value(8).label("Jan 2").build(),
                ChartDataPoint.builder().date("2024-01-03").value(12).label("Jan 3").build(),
                ChartDataPoint.builder().date("2024-01-04").value(7).label("Jan 4").build(),
                ChartDataPoint.builder().date("2024-01-05").value(15).label("Jan 5").build()
        // In real impl, generate last 'days' dates and fill with actual counts
        ));
    }

    @GetMapping("/dashboard/categories")
    @Operation(summary = "Get category distribution")
    public Mono<List<DistributionItem>> getCategoryDistribution() {
        return getOrganizationUseCase.getAll() // Inefficient for large datasets, better to have a db aggregation
                .collectList()
                .flatMap(orgs -> {
                    long total = orgs.size();
                    if (total == 0)
                        return Mono.just(Collections.emptyList());

                    // Group by category (assuming category is available on Organization model, if
                    // not, need join)
                    // Currently Organization model has categoryId or similar.
                    // For MVP let's return mock or simple stats if category info missing in
                    // Organization object

                    return categoryUseCase.getAllCategories()
                            .collectList()
                            .map(categories -> {
                                return categories.stream().map(cat -> {
                                    // This is a rough in-memory count, slow but functional for MVP
                                    long count = orgs.stream()
                                            .filter(o -> o.getCategoryIds() != null
                                                    && o.getCategoryIds().contains(cat.getId()))
                                            .count();
                                    double percentage = (double) count / total * 100;
                                    return DistributionItem.builder()
                                            .name(cat.getName())
                                            .value(count)
                                            .percentage((int) Math.round(percentage))
                                            .color(cat.getColor())
                                            .build();
                                }).filter(item -> item.getValue() > 0)
                                        .collect(Collectors.toList());
                            });
                });
    }

    @Data
    @Builder
    public static class ChartDataPoint {
        private String date;
        private int value;
        private String label;
    }

    @Data
    @Builder
    public static class DistributionItem {
        private String name;
        private long value;
        private int percentage;
        private String color;
    }

    @Data
    public static class SuspendRequest {
        private String reason;
    }

}
