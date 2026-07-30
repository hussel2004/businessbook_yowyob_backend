package com.businessbook.backend.application.billing;

import com.businessbook.backend.adapter.out.persistence.advertisement.AdvertisementEntity;
import com.businessbook.backend.adapter.out.persistence.advertisement.AdvertisementR2dbcRepository;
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
 * Campagnes publicitaires payantes.
 *
 * <p>La campagne est créée dès le checkout mais reste non diffusée ({@code isActive = false})
 * tant que l'encaissement n'est pas confirmé : c'est ce qui empêche d'obtenir de la visibilité
 * en abandonnant le paiement en cours de route.
 *
 * <p>Comme pour le Boost, le montant est recalculé depuis {@link BillingCatalog} : le client
 * choisit un emplacement et une durée, jamais un prix.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdCampaignService {

    private static final String SERVICE_CODE = "ADVERTISEMENT";

    private final AdvertisementR2dbcRepository advertisementRepository;
    private final KernelPaymentService paymentService;

    @Value("${app.payment.callback-url:}")
    private String callbackUrl;

    /** Contenu de la campagne, tel que saisi par l'annonceur. */
    public record CampaignDraft(
            String title,
            String description,
            String imageUrl,
            String targetUrl) {
    }

    /** Résultat du checkout : la campagne créée et où payer. */
    public record CheckoutResult(
            AdvertisementEntity advertisement,
            String redirectUrl,
            KernelPaymentService.Status paymentStatus,
            BillingCatalog.AdQuote quote) {
    }

    /**
     * Crée la campagne en attente de paiement et initie l'encaissement.
     *
     * @throws IllegalArgumentException si la durée n'est pas au catalogue
     */
    public Mono<CheckoutResult> checkout(
            UUID organizationId,
            CampaignDraft draft,
            BillingCatalog.AdPlacement placement,
            int days,
            KernelPaymentService.Method method,
            String payerReference) {

        // Montant calculé côté serveur — la durée est validée contre le catalogue.
        BillingCatalog.AdQuote quote = BillingCatalog.quoteAd(placement, days);

        var request = new KernelPaymentService.PaymentRequest(
                SERVICE_CODE,
                idempotencyKey(organizationId, placement, days),
                quote.totalPrice(),
                BillingCatalog.CURRENCY,
                KernelPaymentService.Provider.MYCOOLPAY,
                method,
                payerReference,
                "BusinessBook — Publicité " + placement.name() + " (" + days + " jours)",
                callbackUrl);

        return paymentService.initiate(request)
                .flatMap(order -> {
                    boolean paid = order.status() == KernelPaymentService.Status.SUCCESS;
                    Instant start = Instant.now();

                    AdvertisementEntity entity = AdvertisementEntity.builder()
                            .organizationId(organizationId)
                            .title(draft.title())
                            .description(draft.description())
                            .imageUrl(draft.imageUrl())
                            .targetUrl(draft.targetUrl())
                            .adType(placement.name())
                            // Le rendu public interroge par slot
                            .slot(placement.name())
                            .startDate(start)
                            .endDate(start.plus(days, ChronoUnit.DAYS))
                            // Pas de diffusion tant que le paiement n'est pas acquitté
                            .isActive(paid)
                            .paymentOrderId(order.id())
                            .paymentStatus(order.status().name())
                            .impressions(0L)
                            .clicks(0L)
                            .createdAt(start)
                            .build();

                    return advertisementRepository.save(entity)
                            .map(saved -> new CheckoutResult(
                                    saved, order.redirectUrl(), order.status(), quote));
                });
    }

    /**
     * Confirme le paiement d'une campagne au retour du fournisseur et lance la diffusion.
     * La durée court à partir de la confirmation, pas du checkout : une campagne payée avec
     * quelques minutes de retard ne perd pas de temps d'affichage.
     */
    public Mono<AdvertisementEntity> confirm(UUID organizationId, UUID paymentOrderId) {
        return advertisementRepository.findByOrganizationId(organizationId)
                .filter(ad -> paymentOrderId.equals(ad.getPaymentOrderId()))
                .next()
                .flatMap(ad -> paymentService.refreshOrder(paymentOrderId)
                        .flatMap(order -> {
                            if (Boolean.TRUE.equals(ad.getIsActive())
                                    && order.status() == KernelPaymentService.Status.SUCCESS) {
                                return Mono.just(ad);
                            }

                            ad.setPaymentStatus(order.status().name());
                            ad.setUpdatedAt(Instant.now());

                            if (order.status() == KernelPaymentService.Status.SUCCESS) {
                                long days = ChronoUnit.DAYS.between(ad.getStartDate(), ad.getEndDate());
                                Instant start = Instant.now();
                                ad.setStartDate(start);
                                ad.setEndDate(start.plus(days, ChronoUnit.DAYS));
                                ad.setIsActive(true);
                                log.info("Campagne {} activée jusqu'au {}", ad.getId(), ad.getEndDate());
                            } else {
                                ad.setIsActive(false);
                            }

                            return advertisementRepository.save(ad);
                        }));
    }

    private String idempotencyKey(UUID organizationId, BillingCatalog.AdPlacement placement, int days) {
        long slot = Instant.now().truncatedTo(ChronoUnit.HOURS).getEpochSecond();
        return "ad-" + organizationId + "-" + placement.name() + "-" + days + "-" + slot;
    }
}
