package com.businessbook.backend.application.billing;

import com.businessbook.backend.adapter.out.persistence.billing.BoostSubscriptionEntity;
import com.businessbook.backend.adapter.out.persistence.billing.BoostSubscriptionR2dbcRepository;
import com.businessbook.backend.domain.billing.BillingCatalog;
import com.businessbook.backend.infrastructure.kernel.KernelPaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Abonnement Boost : calcul du montant, encaissement via le kernel, activation.
 *
 * <p>Le montant est toujours recalculé ici depuis {@link BillingCatalog} — le client choisit une
 * formule, jamais un prix.
 *
 * <p>L'encaissement étant asynchrone, l'abonnement naît en {@code PENDING} et ne devient
 * {@code ACTIVE} qu'une fois le paiement confirmé par le kernel, jamais sur la seule parole du
 * client de retour du fournisseur.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BoostSubscriptionService {

    private static final String SERVICE_CODE = "BOOST";

    private final BoostSubscriptionR2dbcRepository subscriptionRepository;
    private final KernelPaymentService paymentService;

    @Value("${app.payment.callback-url:}")
    private String callbackUrl;

    /** Abonnement actif d'une organisation, s'il y en a un. */
    public Mono<BoostSubscriptionEntity> getActiveSubscription(UUID organizationId) {
        return subscriptionRepository.findActiveByOrganizationId(organizationId);
    }

    /** Dernier abonnement connu, quel que soit son état (pour afficher un abonnement expiré). */
    public Mono<BoostSubscriptionEntity> getLatestSubscription(UUID organizationId) {
        return subscriptionRepository.findLatestByOrganizationId(organizationId);
    }

    /**
     * Démarre un abonnement : calcule le montant, initie l'encaissement kernel et enregistre
     * l'abonnement en attente. L'appelant doit rediriger l'utilisateur vers
     * {@code redirectUrl} pour qu'il paie.
     */
    public Mono<CheckoutResult> checkout(
            UUID organizationId,
            BillingCatalog.BoostPlan plan,
            KernelPaymentService.Method method,
            String payerReference) {

        // Le montant vient du catalogue serveur, jamais de la requête.
        var request = new KernelPaymentService.PaymentRequest(
                SERVICE_CODE,
                idempotencyKey(organizationId, plan),
                plan.totalPrice(),
                BillingCatalog.CURRENCY,
                KernelPaymentService.Provider.MYCOOLPAY,
                method,
                payerReference,
                "BusinessBook — Boost " + plan.name().toLowerCase(),
                callbackUrl);

        return paymentService.initiate(request)
                .flatMap(order -> {
                    BoostSubscriptionEntity entity = BoostSubscriptionEntity.builder()
                            .id(UUID.randomUUID())
                            .isNew(true)
                            .organizationId(organizationId)
                            .billingCycle(plan.name())
                            .amountPaid(plan.totalPrice())
                            .currency(BillingCatalog.CURRENCY)
                            .paymentOrderId(order.id())
                            .status(mapStatus(order.status()))
                            .createdAt(Instant.now())
                            .build();

                    // Un double envoi retombe sur le même ordre : un abonnement par paiement.
                    return subscriptionRepository.findFirstByPaymentOrderId(order.id())
                            .switchIfEmpty(Mono.defer(() -> enregistrer(entity, plan, order.status())))
                            .map(saved -> new CheckoutResult(saved, order.redirectUrl(), order.status()));
                });
    }

    /**
     * Confirme un abonnement après le retour de l'utilisateur : demande au kernel de relire le
     * statut auprès du fournisseur, puis active ou marque l'échec.
     */
    public Mono<BoostSubscriptionEntity> confirm(UUID organizationId, UUID paymentOrderId) {
        return subscriptionRepository.findFirstByPaymentOrderId(paymentOrderId)
                .filter(sub -> sub.getOrganizationId().equals(organizationId))
                // Déjà activé, terminé ou non : un même paiement ne sert qu'une fois.
                .flatMap(sub -> sub.getStartedAt() != null ? Mono.just(sub) : paymentService.refreshOrder(paymentOrderId)
                        .flatMap(order -> {
                            sub.setStatus(mapStatus(order.status()));
                            sub.setUpdatedAt(Instant.now());
                            return enregistrer(sub, BillingCatalog.BoostPlan.from(sub.getBillingCycle())
                                    .orElse(BillingCatalog.BoostPlan.MONTHLY), order.status());
                        }));
    }

    /** Une fois payée, la formule s'ajoute à la suite de celle en cours : renouveler tôt ne fait rien perdre. */
    private Mono<BoostSubscriptionEntity> enregistrer(BoostSubscriptionEntity sub, BillingCatalog.BoostPlan plan,
            KernelPaymentService.Status paiement) {
        if (paiement != KernelPaymentService.Status.SUCCESS) {
            return subscriptionRepository.save(sub);
        }
        Instant now = Instant.now();
        return subscriptionRepository.findActiveByOrganizationId(sub.getOrganizationId())
                .mapNotNull(BoostSubscriptionEntity::getExpiresAt)
                .defaultIfEmpty(now)
                .flatMap(finEnCours -> {
                    sub.setStatus("ACTIVE");
                    sub.setStartedAt(now);
                    sub.setExpiresAt(finEnCours.plus(plan.months() * 30L, ChronoUnit.DAYS));
                    log.info("Boost actif pour l'organisation {} jusqu'au {}", sub.getOrganizationId(), sub.getExpiresAt());
                    return subscriptionRepository.save(sub);
                });
    }

    private String mapStatus(KernelPaymentService.Status status) {
        return switch (status) {
            case SUCCESS -> "ACTIVE";
            case FAILED -> "FAILED";
            case CANCELLED -> "CANCELLED";
            case PENDING -> "PENDING";
        };
    }

    /**
     * Clé d'idempotence : un rejeu du même achat (double-clic, retour arrière) retombe sur le même
     * encaissement côté kernel plutôt que d'en créer un second. Le créneau horaire évite de bloquer
     * un renouvellement volontaire plus tard dans la journée.
     */
    private String idempotencyKey(UUID organizationId, BillingCatalog.BoostPlan plan) {
        long slot = Instant.now().truncatedTo(ChronoUnit.HOURS).getEpochSecond();
        return "boost-" + organizationId + "-" + plan.name() + "-" + slot;
    }

    /** Résultat d'un démarrage d'abonnement : où envoyer l'utilisateur pour payer. */
    public record CheckoutResult(
            BoostSubscriptionEntity subscription,
            String redirectUrl,
            KernelPaymentService.Status paymentStatus) {
    }
}
