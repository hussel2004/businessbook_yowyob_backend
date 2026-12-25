package com.businessbook.backend.infrastructure.kernel;

import com.businessbook.backend.adapter.in.web.dto.RegisterRequest;
import com.businessbook.backend.adapter.in.web.dto.kernel.*;
import com.businessbook.backend.infrastructure.exception.BusinessException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * Comptes et connexion : tout est confié au kernel, l'annuaire ne garde aucun mot de passe.
 *
 * <p>Un refus du kernel arrive en 4xx ou, parfois, en 200 avec {@code success=false} ou un {@code errorCode} :
 * les deux deviennent ici la même erreur.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KernelAuthService {

    private static final ParameterizedTypeReference<Answer<DiscoverContextsResponse>> CONTEXTS = new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<Answer<SelectContextResponse>> SESSION = new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<Answer<ForgotPasswordResponse>> ACCOUNTS = new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<Answer<Object>> ANY = new ParameterizedTypeReference<>() {};

    @Qualifier("kernelClient")
    private final WebClient kernelClient;

    /** Comptes ouverts par cette adresse et ce mot de passe ; le kernel trouve seul leur espace. */
    public Mono<DiscoverContextsResponse> discoverContexts(DiscoverContextsRequest request) {
        return call("/api/auth/discover-contexts", Map.of("principal", request.email(), "password", request.password()),
                CONTEXTS, null);
    }

    public Mono<SelectContextResponse> selectContext(SelectContextRequest request) {
        return call("/api/auth/select-context", request, SESSION, null);
    }

    /**
     * Le compte est toujours créé en BUSINESS : PROSPECT a déjà fait échouer le kernel, et tout compte peut inscrire
     * une entreprise. Le choix fait sur le site reste dans l'annuaire, seul à s'en servir.
     */
    public Mono<Void> signUp(RegisterRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("email", request.email());
        body.put("password", request.password());
        body.put("username", request.username());
        body.put("firstName", request.firstName());
        body.put("lastName", request.lastName());
        body.put("displayName", request.displayName());
        body.put("accountType", "BUSINESS");
        return call("/api/auth/sign-up", body, ANY, null).then();
    }

    /** Envoie un lien pour choisir un nouveau mot de passe, un par compte ouvert avec cette adresse. */
    public Mono<Void> sendPasswordReset(String email) {
        return forEachAccount(email, (accounts, account) -> call("/api/auth/password-reset/issue",
                Map.of("selectionToken", accounts.selectionToken(), "contextId", account.contextId()), ANY, null));
    }

    /** Renvoie le lien qui confirme l'adresse. Sans session, le kernel a besoin de l'espace du compte. */
    public Mono<Void> sendEmailVerification(String email) {
        return forEachAccount(email, (accounts, account) -> call("/api/auth/email-verification/resend",
                Map.of("principal", email), ANY, account.tenantId()));
    }

    public Mono<Void> resetPassword(ResetPasswordRequest request) {
        return call("/api/auth/reset-password", request, ANY, null).then();
    }

    public Mono<Void> confirmEmailVerification(ConfirmEmailVerificationRequest request) {
        return call("/api/auth/email-verification/confirm", request, ANY, null).then();
    }

    /**
     * Rien ne dit si l'adresse est connue, ni combien de comptes elle a : la réponse ne doit rien apprendre à qui
     * tape celle d'un autre. Seule une panne se voit.
     */
    private Mono<Void> forEachAccount(String email,
            BiFunction<ForgotPasswordResponse, PasswordResetContext, Mono<Object>> action) {
        return accounts(email)
                .flatMapMany(found -> Flux.range(0, found.contexts().size())
                        // Rien ne garantit qu'un jeton de sélection serve deux fois : chaque compte demande le sien
                        .concatMap(i -> (i == 0 ? Mono.just(found) : accounts(email))
                                .filter(latest -> latest.contexts().size() > i)
                                .flatMap(latest -> action.apply(latest, latest.contexts().get(i)))
                                .onErrorResume(KernelAuthService::isRefusal, e -> Mono.empty())))
                .then()
                .onErrorResume(KernelAuthService::isRefusal, e -> Mono.empty());
    }

    private Mono<ForgotPasswordResponse> accounts(String email) {
        return call("/api/auth/forgot-password", Map.of("principal", email), ACCOUNTS, null)
                .filter(found -> found.selectionToken() != null && found.contexts() != null);
    }

    private <T> Mono<T> call(String uri, Object body, ParameterizedTypeReference<Answer<T>> type, String tenant) {
        return kernelClient.post()
                .uri(uri)
                .headers(headers -> {
                    if (tenant != null) {
                        headers.set("X-Tenant-Id", tenant);
                    }
                })
                .bodyValue(body)
                .retrieve()
                .bodyToMono(type)
                .timeout(Duration.ofSeconds(30))
                .onErrorMap(e -> translate(uri, e))
                .flatMap(answer -> answer.success() && answer.errorCode() == null ? Mono.justOrEmpty(answer.data())
                        : Mono.error(refusal(answer, HttpStatus.BAD_REQUEST)));
    }

    private static BusinessException translate(String uri, Throwable error) {
        if (error instanceof WebClientResponseException response && response.getStatusCode().is4xxClientError()) {
            log.warn("Kernel refused {}: {} {}", uri, response.getStatusCode(), response.getResponseBodyAsString());
            Answer<?> answer = null;
            try {
                answer = response.getResponseBodyAs(Answer.class);
            } catch (RuntimeException unreadable) {
                // Le statut suffit
            }
            HttpStatus status = HttpStatus.resolve(response.getStatusCode().value());
            return refusal(answer, status == null ? HttpStatus.BAD_REQUEST : status);
        }
        log.error("Kernel call to {} failed", uri, error);
        return new BusinessException("Le service de connexion ne répond pas. Réessayez dans un moment.",
                HttpStatus.SERVICE_UNAVAILABLE, "KERNEL_UNAVAILABLE");
    }

    private static BusinessException refusal(Answer<?> answer, HttpStatus status) {
        return new BusinessException(
                answer == null || answer.message() == null ? "Demande refusée par le service de connexion." : answer.message(),
                status, answer == null || answer.errorCode() == null ? "KERNEL_REFUSED" : answer.errorCode());
    }

    private static boolean isRefusal(Throwable error) {
        return error instanceof BusinessException refusal && refusal.getStatus().is4xxClientError()
                && refusal.getStatus() != HttpStatus.TOO_MANY_REQUESTS;
    }

    /** Enveloppe de toutes les réponses du kernel. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Answer<T>(boolean success, T data, String message, String errorCode) {
    }
}
