package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.adapter.in.web.dto.CurrentUserResponse;
import com.businessbook.backend.adapter.in.web.dto.RegisterRequest;
import com.businessbook.backend.adapter.in.web.dto.kernel.*;
import com.businessbook.backend.application.activity.ActivityRepository;
import com.businessbook.backend.application.admin.ModerationService;
import com.businessbook.backend.domain.actor.port.in.ActorUseCase;
import com.businessbook.backend.domain.organization.port.in.CreateOrganizationUseCase;
import com.businessbook.backend.infrastructure.exception.UnauthorizedException;
import com.businessbook.backend.infrastructure.kernel.KernelAuthService;
import com.businessbook.backend.infrastructure.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final KernelAuthService kernelAuthService;
    private final ActorUseCase actorUseCase;
    private final CreateOrganizationUseCase organizationUseCase;
    private final ModerationService moderation;
    private final ActivityRepository activities;

    /**
     * Étape 0 (optionnelle) — vérifie si le compte existe.
     * POST /api/auth/identify
     */
    @PostMapping("/identify")
    public Mono<Object> identify(@Valid @RequestBody IdentifyRequest request) {
        return kernelAuthService.identify(request);
    }

    /**
     * Étape 1 — découverte des contextes (tenants) à partir de email+password.
     * Le kernel résout lui-même les tenants : aucun X-Tenant-Id codé en dur côté client.
     * POST /api/auth/discover-contexts
     */
    @PostMapping("/discover-contexts")
    public Mono<KernelAuthService.KernelWrapper<DiscoverContextsResponse>> discoverContexts(
            @Valid @RequestBody DiscoverContextsRequest request) {
        return kernelAuthService.discoverContexts(request);
    }

    /**
     * Étape 2 — sélection du contexte, retourne le JWT final.
     * POST /api/auth/select-context
     */
    @PostMapping("/select-context")
    public Mono<KernelAuthService.KernelWrapper<SelectContextResponse>> selectContext(
            @Valid @RequestBody SelectContextRequest request) {
        return kernelAuthService.selectContext(request);
    }

    /**
     * Informations de l'utilisateur connecté (extraites du JWT kernel).
     * GET /api/auth/me
     */
    @GetMapping("/me")
    public Mono<CurrentUserResponse> getCurrentUser(@AuthenticationPrincipal AuthenticatedUser user) {
        if (user == null) {
            return Mono.error(new UnauthorizedException("Connexion requise"));
        }
        // accountType = BUSINESS vient uniquement de « devenir commerçant » (actor.accountType). Les
        // permissions kernel ROLE_OWNER / organizations:write ne peuvent pas servir de signal : le kernel
        // les donne à tout propriétaire de tenant dès l'inscription, visiteurs compris.
        return actorUseCase.getOrCreateActor(user.getId())
                // Rattrape les entreprises qui n'ont pas pu être synchronisées avec le kernel
                .flatMap(actor -> organizationUseCase.syncPendingOrganizations(actor.getId())
                        .then(organizationUseCase.importFromKernel(actor.getId()))
                        .then(activities.rememberTenant(actor.getId(), user.getTenantId()))
                        .then(moderation.suspension(actor.getId())
                                .map(motif -> CurrentUserResponse.of(user, actor, motif))
                                .defaultIfEmpty(CurrentUserResponse.of(user, actor, null))));
    }

    /**
     * Création de compte — proxy vers kernel sign-up (nouveau tenant owner).
     * POST /api/auth/sign-up
     */
    @PostMapping("/sign-up")
    public Mono<Object> signUp(@Valid @RequestBody RegisterRequest request) {
        return kernelAuthService.signUp(request)
                .flatMap(reponse -> actorUseCase.rememberSignUp(request.email(), request.firstName(), request.lastName(),
                                request.displayName())
                        .onErrorComplete()
                        .thenReturn(reponse));
    }

    /**
     * Étape 1/3 — découvre les comptes correspondant à cet email (potentiellement dans plusieurs
     * tenants) et émet un selectionToken. N'envoie PAS encore d'email.
     * POST /api/auth/forgot-password
     */
    @PostMapping("/forgot-password")
    public Mono<KernelAuthService.KernelWrapper<ForgotPasswordResponse>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {
        return kernelAuthService.forgotPassword(request);
    }

    /**
     * Étape 2/3 — sélectionne le compte à réinitialiser parmi ceux renvoyés par forgot-password ;
     * déclenche l'envoi effectif de l'email de réinitialisation par le kernel.
     * POST /api/auth/password-reset/issue
     */
    @PostMapping("/password-reset/issue")
    public Mono<KernelAuthService.KernelWrapper<IssuedAuthChallengeResponse>> issuePasswordReset(
            @Valid @RequestBody IssuePasswordResetRequest request) {
        return kernelAuthService.issuePasswordReset(request);
    }

    /**
     * Étape 3/3 — réinitialisation du mot de passe avec le token reçu par email.
     * POST /api/auth/reset-password
     */
    @PostMapping("/reset-password")
    public Mono<KernelAuthService.KernelWrapper<Object>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {
        return kernelAuthService.resetPassword(request);
    }

    /**
     * Confirme la vérification d'email via le token reçu par email (verificationToken).
     * POST /api/auth/email-verification/confirm
     */
    @PostMapping("/email-verification/confirm")
    public Mono<KernelAuthService.KernelWrapper<Object>> confirmEmailVerification(
            @Valid @RequestBody ConfirmEmailVerificationRequest request) {
        return kernelAuthService.confirmEmailVerification(request);
    }

    /**
     * Renvoi de l'email de vérification pour un utilisateur non connecté (mode strict — pas de
     * session tant que l'email n'est pas vérifié). Le tenantId doit avoir été découvert au
     * préalable via POST /api/auth/forgot-password (retourne les contexts par principal).
     * POST /api/auth/email-verification/resend
     */
    @PostMapping("/email-verification/resend")
    public Mono<KernelAuthService.KernelWrapper<IssuedAuthChallengeResponse>> resendEmailVerification(
            @Valid @RequestBody ResendEmailVerificationRequest request) {
        return kernelAuthService.resendEmailVerification(request.email(), request.tenantId());
    }

    /**
     * Logout : côté kernel les tokens sont stateless (TTL 900s).
     * Le client doit simplement supprimer son token local.
     * POST /api/auth/logout
     */
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> logout() {
        return Mono.empty();
    }
}
