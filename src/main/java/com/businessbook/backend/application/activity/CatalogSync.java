package com.businessbook.backend.application.activity;

import com.businessbook.backend.domain.service.model.Service;
import com.businessbook.backend.domain.service.port.out.ServiceRepository;
import com.businessbook.backend.infrastructure.engine.BusinessCoreClient;
import com.businessbook.backend.infrastructure.engine.BusinessCoreClient.Article;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;

/**
 * Tient le catalogue du moteur à jour avec les services de l'annuaire, qui font foi.
 *
 * <p>Enregistrer un service ne dépend jamais du moteur : ce qui n'a pas pu partir est marqué en attente, puis
 * renvoyé par {@code EngineReconciler} ou juste avant la prochaine commande.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CatalogSync {

    /** On ne fait pas attendre le commerçant davantage : la suite se fera en arrière-plan. */
    private static final Duration PATIENCE = Duration.ofSeconds(3);

    private final ActivityRepository activities;
    private final ServiceRepository services;
    private final BusinessCoreClient engine;

    /** À appeler après la création ou la modification d'un service. N'échoue jamais. */
    public Mono<Void> changed(UUID organizationId) {
        return activities.catalogPending(organizationId, true)
                .filter(active -> active)
                .flatMap(active -> activities.find(organizationId))
                .flatMap(activity -> send(activity).timeout(PATIENCE))
                .onErrorResume(e -> reporter(organizationId, e));
    }

    /** À appeler après la suppression d'un service. N'échoue jamais : un article oublié n'est plus proposé nulle part. */
    public Mono<Void> removed(UUID organizationId, UUID serviceId) {
        return activities.find(organizationId)
                .flatMap(activity -> engine.retirerArticle(activity.engine(), serviceId).timeout(PATIENCE))
                .onErrorResume(e -> reporter(organizationId, e));
    }

    /** Envoie tous les services. Le moteur ne réécrit que ce qui a changé. */
    public Mono<Void> send(Activity activity) {
        return services.findByOrganizationId(activity.organizationId())
                .filter(service -> service.getName() != null && !service.getName().isBlank())
                .map(CatalogSync::article)
                .collectList()
                .flatMap(articles -> engine.envoyerCatalogue(activity.engine(), articles))
                .then(activities.catalogPending(activity.organizationId(), false))
                .then();
    }

    private static Article article(Service service) {
        BigDecimal prix = service.unitPrice().orElse(null);
        if (prix == null) {
            return new Article(service.getId(), service.getName(), "SUR_DEVIS", null);
        }
        return prix.signum() == 0 ? new Article(service.getId(), service.getName(), "GRATUIT", null)
                : new Article(service.getId(), service.getName(), "FIXE", prix);
    }

    private static Mono<Void> reporter(UUID organizationId, Throwable e) {
        log.warn("Catalogue de l'entreprise {} non transmis au moteur : {}", organizationId, e.toString());
        return Mono.empty();
    }
}
