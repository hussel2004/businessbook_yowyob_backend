package com.businessbook.backend.infrastructure.kernel;

import com.businessbook.backend.adapter.in.web.dto.kernel.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class KernelAuthService {

    @Qualifier("kernelClient")
    private final WebClient kernelClient;

    public Mono<Object> identify(IdentifyRequest request) {
        return kernelClient.post()
                .uri("/api/auth/identify")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(Object.class)
                .onErrorMap(WebClientResponseException.class, this::mapKernelError);
    }

    public Mono<KernelWrapper<DiscoverContextsResponse>> discoverContexts(DiscoverContextsRequest request) {
        // Kernel uses "principal" — our API uses "email" for clarity
        Map<String, String> kernelBody = Map.of("principal", request.email(), "password", request.password());
        return kernelClient.post()
                .uri("/api/auth/discover-contexts")
                .bodyValue(kernelBody)
                .retrieve()
                .bodyToMono(DiscoverContextsWrapper.class)
                .map(w -> new KernelWrapper<>(w.success(), w.data(), w.message()))
                .onErrorMap(WebClientResponseException.class, this::mapKernelError);
    }

    public Mono<KernelWrapper<SelectContextResponse>> selectContext(SelectContextRequest request) {
        return kernelClient.post()
                .uri("/api/auth/select-context")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(SelectContextWrapper.class)
                .map(w -> new KernelWrapper<>(w.success(), w.data(), w.message()))
                .onErrorMap(WebClientResponseException.class, this::mapKernelError)
                .timeout(Duration.ofSeconds(30), Mono.error(() -> new ResponseStatusException(
                        HttpStatus.GATEWAY_TIMEOUT,
                        "Le service d'authentification ne répond pas. Veuillez réessayer.")));
    }

    public Mono<Object> signUp(com.businessbook.backend.adapter.in.web.dto.RegisterRequest request) {
        Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("email", request.email());
        body.put("password", request.password());
        body.put("username", request.username());
        body.put("firstName", request.firstName());
        body.put("lastName", request.lastName());
        body.put("displayName", request.displayName());
        body.put("accountType", request.accountType());
        return kernelClient.post()
                .uri("/api/auth/sign-up")
                .bodyValue(normalizeSignUpAccountType(body))
                .retrieve()
                .bodyToMono(Object.class)
                .onErrorMap(WebClientResponseException.class, this::mapKernelError);
    }

    /**
     * BusinessBook parle de "VISITOR" en interne (cf. accountType renvoyé par /api/auth/me pour
     * un compte non-professionnel), mais le kernel valide accountType ∈ {PROSPECT, BUSINESS}.
     */
    private Map<String, Object> normalizeSignUpAccountType(Map<String, Object> body) {
        if (!"VISITOR".equals(body.get("accountType"))) {
            return body;
        }
        Map<String, Object> normalized = new java.util.LinkedHashMap<>(body);
        normalized.put("accountType", "PROSPECT");
        return normalized;
    }

    /**
     * Étape 1/3 — découvre les comptes (potentiellement dans plusieurs tenants) correspondant à
     * cet email et émet un selectionToken (300s). N'envoie AUCUN email à ce stade — c'est
     * issuePasswordReset (étape 2) qui déclenche réellement l'envoi.
     * Kernel utilise "principal" — notre API utilise "email" pour cohérence avec discoverContexts.
     */
    public Mono<KernelWrapper<ForgotPasswordResponse>> forgotPassword(ForgotPasswordRequest request) {
        Map<String, String> kernelBody = Map.of("principal", request.email());
        return kernelClient.post()
                .uri("/api/auth/forgot-password")
                .bodyValue(kernelBody)
                .retrieve()
                .bodyToMono(ForgotPasswordWrapper.class)
                .map(w -> new KernelWrapper<>(w.success(), w.data(), w.message()))
                .onErrorMap(WebClientResponseException.class, this::mapKernelError);
    }

    /**
     * Étape 2/3 — sélectionne le contexte (tenant/compte) parmi ceux renvoyés par forgotPassword
     * et déclenche l'envoi effectif de l'email de réinitialisation par le kernel.
     */
    public Mono<KernelWrapper<IssuedAuthChallengeResponse>> issuePasswordReset(IssuePasswordResetRequest request) {
        return kernelClient.post()
                .uri("/api/auth/password-reset/issue")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(IssuedAuthChallengeWrapper.class)
                .map(w -> new KernelWrapper<>(w.success(), w.data(), w.message()))
                .onErrorMap(WebClientResponseException.class, this::mapKernelError);
    }

    /**
     * Étape 3/3 — complète la réinitialisation avec le token reçu par email (resetToken, distinct
     * du selectionToken de l'étape 1). Champs identiques à ceux attendus par le kernel — aucune
     * traduction nécessaire ici.
     */
    public Mono<KernelWrapper<Object>> resetPassword(ResetPasswordRequest request) {
        return kernelClient.post()
                .uri("/api/auth/reset-password")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(ResetPasswordWrapper.class)
                .map(w -> new KernelWrapper<>(w.success(), w.data(), w.message()))
                .onErrorMap(WebClientResponseException.class, this::mapKernelError);
    }

    /**
     * Confirme la vérification d'email avec le token reçu par email (verificationToken — distinct
     * du resetToken de mot de passe). Le kernel réel expose ceci sous
     * /api/auth/email-verification/confirm (pas /api/auth/verify-email).
     */
    public Mono<KernelWrapper<Object>> confirmEmailVerification(ConfirmEmailVerificationRequest request) {
        return kernelClient.post()
                .uri("/api/auth/email-verification/confirm")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(ConfirmEmailVerificationWrapper.class)
                .map(w -> new KernelWrapper<>(w.success(), w.data(), w.message()))
                .onErrorMap(WebClientResponseException.class, this::mapKernelError);
    }

    /**
     * Renvoi de l'email de vérification pour un utilisateur NON connecté (compte fraîchement
     * inscrit, pas encore de session — mode strict). Le kernel résout le tenant via l'en-tête
     * X-Tenant-Id (pas de JWT disponible à ce stade) — voir TenantWebFilter côté kernel.
     * Le tenantId doit avoir été découvert au préalable via forgotPassword() (même mécanisme de
     * découverte de comptes par principal, réutilisé ici).
     */
    public Mono<KernelWrapper<IssuedAuthChallengeResponse>> resendEmailVerification(String email, String tenantId) {
        Map<String, String> kernelBody = Map.of("principal", email);
        return kernelClient.post()
                .uri("/api/auth/email-verification/resend")
                .header("X-Tenant-Id", tenantId)
                .bodyValue(kernelBody)
                .retrieve()
                .bodyToMono(IssuedAuthChallengeWrapper.class)
                .map(w -> new KernelWrapper<>(w.success(), w.data(), w.message()))
                .onErrorMap(WebClientResponseException.class, this::mapKernelError);
    }

    private Throwable mapKernelError(WebClientResponseException ex) {
        log.error("Kernel error {}: {}", ex.getStatusCode(), ex.getResponseBodyAsString());
        // Propagate the same HTTP status to the frontend
        return new ResponseStatusException(
                HttpStatus.valueOf(ex.getStatusCode().value()),
                ex.getResponseBodyAsString()
        );
    }

    // Internal wrappers to deserialise kernel's { success, data, message } envelope
    @JsonIgnoreProperties(ignoreUnknown = true)
    private record DiscoverContextsWrapper(boolean success, DiscoverContextsResponse data, String message) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record SelectContextWrapper(boolean success, SelectContextResponse data, String message) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ForgotPasswordWrapper(boolean success, ForgotPasswordResponse data, String message) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record IssuedAuthChallengeWrapper(boolean success, IssuedAuthChallengeResponse data, String message) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ResetPasswordWrapper(boolean success, Object data, String message) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ConfirmEmailVerificationWrapper(boolean success, Object data, String message) {}

    public record KernelWrapper<T>(boolean success, T data, String message) {}
}
