package com.businessbook.backend.infrastructure.kernel;

import com.businessbook.backend.domain.actor.port.out.KernelActorSyncPort;
import com.businessbook.backend.infrastructure.security.AuthenticatedUser;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class KernelSyncService implements KernelActorSyncPort {

    @Qualifier("kernelClient")
    private final WebClient kernelClient;

    @Override
    public Mono<KernelAccount> currentAccount() {
        return userJwt()
                .flatMap(jwt -> kernelClient.get()
                        .uri("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt)
                        .retrieve()
                        .bodyToMono(AccountWrapper.class))
                .filter(w -> w.data() != null && w.data().email() != null && !w.data().email().isBlank())
                .map(w -> new KernelAccount(w.data().email().trim().toLowerCase(Locale.ROOT), w.data().username()));
    }

    @Override
    public Mono<UUID> registerBusinessActor(String name) {
        return userJwt()
                .flatMap(jwt -> kernelClient.post()
                        .uri("/api/actors/onboarding")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt)
                        .bodyValue(Map.of("name", name))
                        .retrieve()
                        .bodyToMono(BusinessActorWrapper.class)
                        .map(w -> UUID.fromString(w.data().id()))
                        .doOnSuccess(id -> log.info("Kernel business actor registered: {}", id))
                        .onErrorResume(WebClientResponseException.class, ex -> {
                            if (ex.getStatusCode().value() == 409) {
                                // Business actor already exists — fetch the existing profile
                                log.info("Business actor already exists on kernel, fetching existing ID");
                                return fetchExistingBusinessActorId(jwt);
                            }
                            log.error("Kernel actor onboarding failed {}: {}", ex.getStatusCode(), ex.getResponseBodyAsString());
                            return Mono.error(new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                                    "Kernel actor sync failed: " + ex.getResponseBodyAsString()));
                        }));
    }

    @Override
    public Mono<UUID> registerOrganization(UUID businessActorId, String code, String longName, String shortName) {
        Map<String, Object> body = Map.of(
                "businessActorId", businessActorId.toString(),
                "code", code,
                "longName", longName,
                "shortName", shortName,
                "service", "ORGANIZATION"
        );
        return userJwt()
                .flatMap(jwt -> kernelClient.post()
                        .uri("/api/organizations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt)
                        .bodyValue(body)
                        .retrieve()
                        .bodyToMono(KernelOrgWrapper.class)
                        .map(w -> UUID.fromString(w.data().id()))
                        .doOnSuccess(id -> log.info("Kernel organization registered: {}", id))
                        .onErrorMap(WebClientResponseException.class, ex -> {
                            log.error("Kernel org creation failed {}: {}", ex.getStatusCode(), ex.getResponseBodyAsString());
                            return new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                                    "Kernel org sync failed: " + ex.getResponseBodyAsString());
                        }));
    }

    @Override
    public Flux<KernelOrgSnapshot> listOrganizations(UUID businessActorId) {
        return userJwt()
                .flatMapMany(jwt -> kernelClient.get()
                        .uri("/api/actors/me/organizations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt)
                        .retrieve()
                        .bodyToMono(KernelOrgListWrapper.class)
                        .flatMapMany(wrapper -> {
                            if (wrapper.data() == null) return Flux.empty();
                            return Flux.fromIterable(wrapper.data());
                        })
                        .map(item -> new KernelOrgSnapshot(
                                UUID.fromString(item.id()),
                                item.code(),
                                item.longName(),
                                item.shortName()))
                        .doOnNext(s -> log.info("Kernel org found: {} ({})", s.longName(), s.kernelOrgId()))
                        .onErrorResume(WebClientResponseException.class, ex -> {
                            log.warn("Kernel org listing failed {}: {}", ex.getStatusCode(), ex.getResponseBodyAsString());
                            return Flux.empty();
                        }));
    }

    @Override
    public Mono<Void> deleteOrganization(UUID kernelOrgId) {
        return userJwt()
                .flatMap(jwt -> kernelClient.delete()
                        .uri("/api/organizations/{id}", kernelOrgId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt)
                        .retrieve()
                        .toBodilessEntity()
                        .then()
                        .doOnSuccess(v -> log.info("Kernel organization deleted: {}", kernelOrgId))
                        .onErrorResume(WebClientResponseException.class, ex -> {
                            log.warn("Kernel org delete failed {}: {}", ex.getStatusCode(), ex.getResponseBodyAsString());
                            return Mono.empty();
                        }));
    }

    @Override
    public Mono<Void> relaxTenantApprovalRequirements() {
        return userJwt()
                .flatMap(jwt -> kernelClient.get()
                        .uri("/api/administration/settings/platform-options")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt)
                        .retrieve()
                        .bodyToMono(PlatformOptionsWrapper.class)
                        .map(PlatformOptionsWrapper::data)
                        .flatMap(options -> {
                            if (!options.requireBusinessActorApproval() && !options.requireOrganizationApproval()) {
                                return Mono.empty();
                            }
                            Map<String, Object> body = Map.of(
                                    "requireBusinessActorApproval", false,
                                    "requireOrganizationApproval", false,
                                    "allowOrganizationSelfServiceCreation", options.allowOrganizationSelfServiceCreation(),
                                    "allowAgencySelfServiceCreation", options.allowAgencySelfServiceCreation(),
                                    "allowRoleCloning", options.allowRoleCloning(),
                                    "allowAgencyScopedCustomRoles", options.allowAgencyScopedCustomRoles(),
                                    "allowOrganizationAdminsToGovernAgencies", options.allowOrganizationAdminsToGovernAgencies(),
                                    "allowBusinessActorSelfReactivation", options.allowBusinessActorSelfReactivation());
                            return kernelClient.put()
                                    .uri("/api/administration/settings/platform-options")
                                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt)
                                    .bodyValue(body)
                                    .retrieve()
                                    .bodyToMono(PlatformOptionsWrapper.class)
                                    .doOnSuccess(w -> log.info("Relaxed business-actor/organization approval requirement for tenant"))
                                    .then();
                        }))
                .onErrorResume(ex -> {
                    log.warn("Failed to relax tenant approval requirements — self-service org creation may still require manual kernel approval: {}",
                            ex.getMessage());
                    return Mono.empty();
                });
    }

    private Mono<UUID> fetchExistingBusinessActorId(String jwt) {
        return kernelClient.get()
                .uri("/api/actors/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt)
                .retrieve()
                .bodyToMono(BusinessActorWrapper.class)
                .map(w -> UUID.fromString(w.data().id()))
                .doOnSuccess(id -> log.info("Retrieved existing kernel business actor: {}", id));
    }

    private Mono<String> userJwt() {
        return ReactiveSecurityContextHolder.getContext()
                .map(ctx -> ctx.getAuthentication().getPrincipal())
                .cast(AuthenticatedUser.class)
                .map(AuthenticatedUser::getRawToken)
                .filter(jwt -> jwt != null && !jwt.isBlank())
                .switchIfEmpty(Mono.error(new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "No user session available for kernel sync")));
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record AccountWrapper(boolean success, AccountData data) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record AccountData(String email, String username) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record BusinessActorWrapper(boolean success, BusinessActorData data, String message) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record BusinessActorData(String id, String tenantId, String actorId) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record KernelOrgWrapper(boolean success, KernelOrgData data, String message) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record KernelOrgData(String id, String tenantId, String businessActorId) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record KernelOrgListWrapper(boolean success, List<KernelOrgListItem> data) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record KernelOrgListItem(String id, String code, String longName, String shortName) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record PlatformOptionsWrapper(boolean success, PlatformOptionsData data, String message) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record PlatformOptionsData(
            boolean requireBusinessActorApproval,
            boolean requireOrganizationApproval,
            boolean allowOrganizationSelfServiceCreation,
            boolean allowAgencySelfServiceCreation,
            boolean allowRoleCloning,
            boolean allowAgencyScopedCustomRoles,
            boolean allowOrganizationAdminsToGovernAgencies,
            boolean allowBusinessActorSelfReactivation) {}
}
