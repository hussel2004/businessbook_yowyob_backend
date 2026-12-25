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
     * Comptes ouverts par cette adresse et ce mot de passe.
     * POST /api/auth/discover-contexts
     */
    @PostMapping("/discover-contexts")
    public Mono<DiscoverContextsResponse> discoverContexts(@Valid @RequestBody DiscoverContextsRequest request) {
        return kernelAuthService.discoverContexts(request);
    }

    /**
     * Ouvre la session du compte choisi : rend le jeton du kernel, valable le temps qu'il indique.
     * POST /api/auth/select-context
     */
    @PostMapping("/select-context")
    public Mono<SelectContextResponse> selectContext(@Valid @RequestBody SelectContextRequest request) {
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
     * Crée le compte dans le kernel, qui envoie le lien de confirmation, et garde le nom pour la première connexion.
     * POST /api/auth/sign-up
     */
    @PostMapping("/sign-up")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<Void> signUp(@Valid @RequestBody RegisterRequest request) {
        return kernelAuthService.signUp(request)
                .then(actorUseCase.rememberSignUp(request.email(), request.firstName(), request.lastName(),
                        request.displayName(), "BUSINESS".equals(request.accountType())).onErrorComplete());
    }

    /**
     * Envoie un lien pour choisir un nouveau mot de passe. Même réponse que l'adresse soit connue ou non.
     * POST /api/auth/forgot-password
     */
    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> forgotPassword(@Valid @RequestBody EmailRequest request) {
        return kernelAuthService.sendPasswordReset(request.email());
    }

    /**
     * Enregistre le nouveau mot de passe avec le jeton reçu par e-mail.
     * POST /api/auth/reset-password
     */
    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        return kernelAuthService.resetPassword(request);
    }

    /**
     * Confirme l'adresse avec le jeton reçu par e-mail.
     * POST /api/auth/email-verification/confirm
     */
    @PostMapping("/email-verification/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> confirmEmailVerification(@Valid @RequestBody ConfirmEmailVerificationRequest request) {
        return kernelAuthService.confirmEmailVerification(request);
    }

    /**
     * Renvoie le lien de confirmation. Même réponse que l'adresse soit connue ou non.
     * POST /api/auth/email-verification/resend
     */
    @PostMapping("/email-verification/resend")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> resendEmailVerification(@Valid @RequestBody EmailRequest request) {
        return kernelAuthService.sendEmailVerification(request.email());
    }
}
