package com.businessbook.backend.application.order;

import com.businessbook.backend.application.activity.ActivityRepository;
import com.businessbook.backend.application.activity.CatalogSync;
import com.businessbook.backend.application.order.Order.Party;
import com.businessbook.backend.infrastructure.engine.EngineRefusal;
import com.businessbook.backend.infrastructure.engine.EngineUnavailable;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;

/**
 * Reprend ce qu'une coupure du moteur a laissé en plan : demandes sans réponse, créneaux à rendre, services à
 * envoyer. Tout ce qui est répété ici peut l'être sans risque, y compris par deux serveurs à la fois.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EngineReconciler {

    private static final Duration ABANDON = Duration.ofHours(24);
    private static final int EN_PARALLELE = 4;

    private final OrderRepository orders;
    private final OrderService service;
    private final OrderNotices notices;
    private final ActivityRepository activities;
    private final CatalogSync catalog;

    @Scheduled(initialDelayString = "${engine.reconcile-delay}", fixedDelayString = "${engine.reconcile-delay}")
    public Mono<Void> run() {
        return missedBookings().then(pendingCatalogs()).then(unansweredOrders()).then(slotsToRelease());
    }

    /** L'heure du rendez-vous est passée sans réponse de l'entreprise : le client doit le savoir. */
    private Mono<Void> missedBookings() {
        return orders.missed().concatMap(o -> isoler(o, orders.move(o, OrderStatus.CANCELLED, null, Party.SYSTEM)
                .filter(fait -> fait)
                .flatMap(fait -> orders.find(o.id()))
                .flatMap(annulee -> service.releaseNow(annulee).then(notices.customer(annulee))))).then();
    }

    private Mono<Void> pendingCatalogs() {
        return activities.withPendingCatalog()
                .flatMap(a -> catalog.send(a).onErrorResume(e -> {
                    log.debug("Catalogue de {} toujours en attente : {}", a.organizationId(), e.getMessage());
                    return Mono.empty();
                }), EN_PARALLELE).then();
    }

    private Mono<Void> unansweredOrders() {
        return orders.unanswered().flatMap(o -> isoler(o, activities.find(o.organizationId())
                .flatMap(activity -> service.submit(activity, o)
                        .flatMap(reprise -> notices.customer(reprise).thenReturn(true)))
                .switchIfEmpty(Mono.defer(() -> fail(o, "Cette entreprise ne prend plus de demande en ligne.").thenReturn(true)))
                .then()
                .onErrorResume(EngineRefusal.class, refus -> fail(o, refus.getMessage()))
                .onErrorResume(EngineUnavailable.class, e -> tropTard(o) ? fail(o, null) : Mono.empty())), EN_PARALLELE).then();
    }

    private static boolean tropTard(Order o) {
        Instant maintenant = Instant.now();
        return o.createdAt().plus(ABANDON).isBefore(maintenant)
                || o.slotStart() != null && o.slotStart().isBefore(maintenant);
    }

    private Mono<Void> fail(Order o, String raison) {
        return orders.fail(o, raison).filter(fait -> fait)
                .flatMap(fait -> orders.find(o.id()))
                .flatMap(notices::customer);
    }

    private Mono<Void> slotsToRelease() {
        return orders.slotsToRelease().flatMap(o -> isoler(o, activities.find(o.organizationId())
                .flatMap(activity -> service.release(activity, o).thenReturn(true))
                // Activité fermée depuis : il n'y a plus d'agenda où rendre le créneau
                .switchIfEmpty(Mono.defer(() -> orders.slotReleased(o.id()).thenReturn(true)))
                .then()), EN_PARALLELE).then();
    }

    /** Une demande qui pose problème n'empêche pas de reprendre les autres. */
    private static Mono<Void> isoler(Order o, Mono<Void> traitement) {
        return traitement.onErrorResume(e -> {
            log.warn("Reprise de la demande {} reportée : {}", o.reference(), e.toString());
            return Mono.empty();
        });
    }
}
