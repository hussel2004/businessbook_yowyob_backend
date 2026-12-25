package com.businessbook.backend.application.order;

import com.businessbook.backend.adapter.in.web.dto.PageResponse;
import com.businessbook.backend.application.activity.Activity;
import com.businessbook.backend.application.activity.ActivityRepository;
import com.businessbook.backend.application.activity.ActivityRepository.Business;
import com.businessbook.backend.application.activity.CatalogSync;
import com.businessbook.backend.application.activity.OrderKind;
import com.businessbook.backend.application.order.Order.Action;
import com.businessbook.backend.application.order.Order.Party;
import com.businessbook.backend.domain.service.model.Service;
import com.businessbook.backend.domain.service.port.out.ServiceRepository;
import com.businessbook.backend.infrastructure.engine.BusinessCoreClient;
import com.businessbook.backend.infrastructure.engine.BusinessCoreClient.Resultat;
import com.businessbook.backend.infrastructure.engine.EngineRefusal;
import com.businessbook.backend.infrastructure.engine.EngineUnavailable;
import com.businessbook.backend.infrastructure.exception.BusinessException;
import com.businessbook.backend.infrastructure.exception.ForbiddenException;
import com.businessbook.backend.infrastructure.exception.NotFoundException;
import com.businessbook.backend.infrastructure.exception.ValidationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Commandes, réservations et devis.
 *
 * <p>La demande est d'abord enregistrée ici, puis exécutée par Business Core qui la chiffre, applique les règles du
 * commerçant et prend le créneau. Son identifiant sert de clé d'idempotence : si la réponse se perd, on répète
 * l'appel sans risque de doublon ({@link EngineReconciler}).
 */
@Slf4j
@Component
public class OrderService {

    /** Un client qui multiplie les demandes sans attendre de réponse se trompe, ou abuse. */
    private static final int WAITING_MAX = 10;
    /** Sans les caractères que l'on confond au téléphone : 0 et O, 1, I et L. */
    private static final String REFERENCE = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";

    private final OrderRepository orders;
    private final ActivityRepository activities;
    private final ServiceRepository services;
    private final CatalogSync catalog;
    private final BusinessCoreClient engine;
    private final OrderNotices notices;
    private final ZoneId zone;
    private final SecureRandom random = new SecureRandom();

    public OrderService(OrderRepository orders, ActivityRepository activities, ServiceRepository services,
                        CatalogSync catalog, BusinessCoreClient engine, OrderNotices notices,
                        @Value("${app.time-zone}") ZoneId zone) {
        this.orders = orders;
        this.activities = activities;
        this.services = services;
        this.catalog = catalog;
        this.engine = engine;
        this.notices = notices;
        this.zone = zone;
    }

    // ==================== Le client passe une demande ====================

    /** @param expectedPrice prix unitaire que le client a sous les yeux */
    public record Demand(UUID id, OrderKind kind, UUID serviceId, int quantity, Instant slot, UUID agencyId,
                         String customerName, String customerPhone, String note, BigDecimal expectedPrice) {
    }

    private record Prepared(Activity activity, Order order) {
    }

    /**
     * Enregistre et transmet une demande. Un refus du moteur est rendu tel quel et ne laisse rien. Un moteur muet
     * laisse la demande {@code PROCESSING} : elle sera reprise, et le client prévenu.
     */
    public Mono<Order> place(UUID organizationId, UUID customerId, Demand demand) {
        Mono<Order> dejaRecue = orders.find(demand.id()).flatMap(o ->
                o.customerId().equals(customerId) && o.organizationId().equals(organizationId) ? Mono.just(o)
                        : Mono.error(new BusinessException("Cette demande existe déjà. Rechargez la page et recommencez.",
                        HttpStatus.CONFLICT, "ORDER_EXISTS")));
        return dejaRecue.switchIfEmpty(Mono.defer(() -> prepare(organizationId, customerId, demand)
                .flatMap(p -> orders.insert(p.order())
                        .then(Mono.defer(() -> submit(p.activity(), p.order())))
                        .onErrorResume(EngineRefusal.class, refus -> orders.discard(p.order().id())
                                .then(clear(p.activity(), refus)))
                        .onErrorResume(EngineUnavailable.class, e -> orders.find(p.order().id())))
                // Double clic : le premier envoi a gagné, on rend sa demande
                .onErrorResume(DataIntegrityViolationException.class, e -> dejaRecue.switchIfEmpty(Mono.error(e)))));
    }

    private Mono<Prepared> prepare(UUID organizationId, UUID customerId, Demand demand) {
        return activities.business(organizationId)
                .filter(Business::open)
                .switchIfEmpty(Mono.error(new NotFoundException("Entreprise introuvable")))
                .flatMap(business -> Objects.equals(business.ownerId(), customerId)
                        ? Mono.<Activity>error(new ForbiddenException("Vous ne pouvez pas commander dans votre propre entreprise."))
                        : activities.find(organizationId))
                .filter(activity -> !activity.paused())
                .switchIfEmpty(Mono.error(OrderService::closed))
                .flatMap(activity -> Mono.zip(service(organizationId, demand.serviceId()),
                                checkAgency(organizationId, demand.agencyId()), orders.waiting(organizationId, customerId))
                        .map(t -> {
                            if (t.getT3() >= WAITING_MAX) {
                                throw new BusinessException("Vous avez déjà " + t.getT3() + " demandes sans réponse dans cette "
                                        + "entreprise. Attendez qu'elle réponde ou annulez-en une.",
                                        HttpStatus.CONFLICT, "TOO_MANY_WAITING");
                            }
                            return new Prepared(activity, order(activity, t.getT1().orElse(null), customerId, demand));
                        }));
    }

    private Mono<Optional<Service>> service(UUID organizationId, UUID serviceId) {
        return serviceId == null ? Mono.just(Optional.empty()) : services.findById(serviceId)
                .filter(s -> s.getOrganizationId().equals(organizationId))
                .switchIfEmpty(Mono.error(new NotFoundException("Ce service n'existe plus.")))
                .map(Optional::of);
    }

    private Mono<Boolean> checkAgency(UUID organizationId, UUID agencyId) {
        return agencyId == null ? Mono.just(true) : orders.agencyBelongsTo(agencyId, organizationId)
                .filter(ok -> ok)
                .switchIfEmpty(Mono.error(new ValidationException("Cette agence n'appartient pas à l'entreprise.")));
    }

    private Order order(Activity activity, Service service, UUID customerId, Demand d) {
        if (service != null && activity.kindOf(service).orElse(null) != d.kind()) {
            throw new BusinessException("« " + service.getName() + " » n'est plus proposé de cette façon. Rechargez la page.",
                    HttpStatus.CONFLICT, "OFFER_CHANGED");
        }
        if (service == null && !(d.kind() == OrderKind.BOOKING && activity.bookableWithoutService()
                || d.kind() == OrderKind.QUOTE && activity.offers(OrderKind.QUOTE))) {
            throw new ValidationException("Choisissez un service.");
        }
        if (d.kind() == OrderKind.BOOKING && d.slot() == null) {
            throw new ValidationException("Choisissez un créneau.");
        }
        if (d.kind() == OrderKind.QUOTE && service == null && d.note() == null) {
            throw new ValidationException("Décrivez votre besoin pour obtenir un devis.");
        }
        BigDecimal price = service == null || d.kind() == OrderKind.QUOTE ? null : service.unitPrice().orElse(null);
        if (price != null && d.expectedPrice() != null && price.compareTo(d.expectedPrice()) != 0) {
            throw new BusinessException("Le prix a changé : il est maintenant de " + OrderNotices.montant(price) + ".",
                    HttpStatus.CONFLICT, EngineRefusal.PRICE_CHANGED);
        }
        return Order.builder().id(d.id()).reference(reference()).organizationId(activity.organizationId())
                .customerId(customerId).kind(d.kind()).status(OrderStatus.PROCESSING).agencyId(d.agencyId())
                .serviceId(service == null ? null : service.getId()).serviceName(service == null ? null : service.getName())
                .durationMinutes(d.kind() == OrderKind.BOOKING && service != null ? service.getDurationMinutes() : null)
                .quantity(d.quantity()).unitPrice(price).slotStart(d.kind() == OrderKind.BOOKING ? d.slot() : null)
                .customerName(d.customerName()).customerPhone(d.customerPhone()).note(d.note())
                .build();
    }

    private String reference() {
        return random.ints(6, 0, REFERENCE.length()).mapToObj(i -> String.valueOf(REFERENCE.charAt(i)))
                .collect(Collectors.joining());
    }

    /** Ce que le client peut faire d'un refus formulé pour des développeurs. */
    private Mono<Order> clear(Activity activity, EngineRefusal refus) {
        return "ENTREPRISE_NON_ACTIVE".equals(refus.getErrorCode())
                ? activities.pause(activity.organizationId(), true).then(Mono.error(closed())) : Mono.error(refus);
    }

    private static BusinessException closed() {
        return new BusinessException("Cette entreprise ne prend pas de demande en ligne pour le moment.",
                HttpStatus.CONFLICT, "ACTIVITY_CLOSED");
    }

    // ==================== Dialogue avec le moteur ====================

    /**
     * Fait exécuter la demande et enregistre la réponse. Peut être répété. Si le moteur ne connaît pas encore le
     * service ou son prix, le catalogue est renvoyé et la demande réessayée une fois.
     */
    Mono<Order> submit(Activity activity, Order order) {
        Mono<Resultat> execution = Mono.defer(() -> execute(activity, order));
        Mono<Void> catalogue = Mono.defer(() -> sendCatalog(activity));
        boolean article = order.serviceId() != null;
        return (article && activity.catalogPending() ? catalogue : Mono.<Void>empty())
                .then(execution)
                .onErrorResume(EngineRefusal.class, refus -> article && refus.staleCatalog()
                        ? catalogue.then(execution) : Mono.error(refus))
                .flatMap(resultat -> orders.confirm(order.id(), resultat))
                .flatMap(nouvelle -> orders.find(order.id())
                        .flatMap(o -> (nouvelle ? notices.received(o) : Mono.<Void>empty()).thenReturn(o)));
    }

    private Mono<Resultat> execute(Activity activity, Order order) {
        Map<String, Object> parametres = new HashMap<>();
        parametres.put("quantite", order.quantity());
        if (order.serviceId() != null) {
            parametres.put("offreId", order.serviceId());
        }
        if (order.unitPrice() != null) {
            parametres.put("prixAttendu", order.unitPrice());
        }
        if (order.slotStart() != null) {
            parametres.put("creneau", order.slotStart().atZone(zone).toOffsetDateTime().toString());
        }
        if (order.durationMinutes() != null) {
            parametres.put("dureeMinutes", order.durationMinutes());
        }
        return engine.executer(activity.engine(), order.kind().operation(), order.id(), parametres);
    }

    /** Un article que le moteur refuse ne doit pas empêcher de commander les autres. */
    private Mono<Void> sendCatalog(Activity activity) {
        return catalog.send(activity).onErrorResume(EngineRefusal.class, e -> {
            log.warn("Le moteur refuse le catalogue de l'entreprise {} : {}", activity.organizationId(), e.getMessage());
            return Mono.empty();
        });
    }

    /**
     * Rend le créneau d'une réservation abandonnée. Sans référence connue, la demande est répétée pour l'obtenir :
     * si le moteur l'avait exécutée il rend la même, sinon il la refuse ou la prend, et on l'annule aussitôt.
     */
    Mono<Void> release(Activity activity, Order order) {
        Mono<UUID> reservation = order.engineReservationId() != null ? Mono.just(order.engineReservationId())
                : execute(activity, order).mapNotNull(r -> r.details() == null ? null : r.details().reservationId());
        return reservation.flatMap(id -> engine.annulerReservation(activity.engine(), id))
                .onErrorResume(EngineRefusal.class, e -> Mono.empty())
                .then(orders.slotReleased(order.id()));
    }

    // ==================== Suites données à une demande ====================

    public Mono<Order> mine(UUID orderId, UUID customerId) {
        return orders.find(orderId).filter(o -> o.customerId().equals(customerId)).switchIfEmpty(Mono.error(OrderService::missing));
    }

    public Mono<PageResponse<Order>> ofCustomer(UUID customerId, int page, int size) {
        return orders.ofCustomer(customerId, page, size);
    }

    public Mono<Order> cancelMine(UUID orderId, UUID customerId) {
        return mine(orderId, customerId)
                .flatMap(o -> move(o, Party.CUSTOMER, Action.CANCEL, OrderStatus.CANCELLED, null)
                        // L'entreprise n'a jamais entendu parler d'une demande encore en cours d'envoi
                        .flatMap(annulee -> (o.status() == OrderStatus.PROCESSING ? Mono.<Void>empty()
                                : notices.cancelledByCustomer(annulee)).thenReturn(annulee)));
    }

    /** @param amount montant que le client a lu : l'entreprise a pu modifier son devis entre-temps */
    public Mono<Order> acceptQuote(UUID orderId, UUID customerId, BigDecimal amount) {
        return mine(orderId, customerId)
                .filter(o -> o.amount() == null || amount != null && o.amount().compareTo(amount) == 0)
                .switchIfEmpty(Mono.error(() -> new BusinessException("Le montant du devis a changé. Relisez-le avant d'accepter.",
                        HttpStatus.CONFLICT, "QUOTE_CHANGED")))
                .flatMap(o -> move(o, Party.CUSTOMER, Action.ACCEPT_QUOTE, OrderStatus.ACCEPTED, null))
                .flatMap(o -> notices.quoteAccepted(o).thenReturn(o));
    }

    /**
     * Réponse de l'entreprise.
     *
     * @param message facultatif pour accepter ou terminer, obligatoire pour refuser ou annuler
     */
    public Mono<Order> answer(UUID orderId, OrderStatus to, String message) {
        Action action = switch (to) {
            case ACCEPTED -> Action.ACCEPT;
            case REJECTED -> Action.REJECT;
            case COMPLETED -> Action.COMPLETE;
            case CANCELLED -> Action.CANCEL;
            default -> throw new ValidationException("État demandé inconnu : " + to);
        };
        if ((action == Action.REJECT || action == Action.CANCEL) && message == null) {
            throw new ValidationException("Expliquez pourquoi : votre client recevra ce message.");
        }
        return orders.find(orderId).switchIfEmpty(Mono.error(OrderService::missing))
                .flatMap(o -> move(o, Party.BUSINESS, action, to, message))
                .flatMap(o -> (to == OrderStatus.COMPLETED
                        ? orders.verifyReviews(o.organizationId(), o.customerId()) : Mono.<Void>empty())
                        .then(notices.customer(o)).thenReturn(o));
    }

    public Mono<Order> quote(UUID orderId, BigDecimal amount, String message) {
        return orders.find(orderId).switchIfEmpty(Mono.error(OrderService::missing))
                .flatMap(o -> require(o, Party.BUSINESS, Action.QUOTE).then(orders.quote(o, amount, message)))
                .flatMap(fait -> fait ? orders.find(orderId) : Mono.error(OrderService::moved))
                .flatMap(o -> notices.customer(o).thenReturn(o));
    }

    private Mono<Order> move(Order order, Party by, Action action, OrderStatus to, String message) {
        return require(order, by, action)
                .then(orders.move(order, to, message, to == OrderStatus.CANCELLED ? by : null))
                .flatMap(fait -> fait ? orders.find(order.id()) : Mono.error(OrderService::moved))
                .flatMap(o -> releaseNow(o).thenReturn(o));
    }

    private static Mono<Void> require(Order order, Party by, Action action) {
        return order.actions(by, Instant.now()).contains(action) ? Mono.empty() : Mono.error(moved());
    }

    /** Rend le créneau tout de suite si possible ; sinon la reprise s'en charge. */
    Mono<Void> releaseNow(Order order) {
        if (!order.slotReleasePending() || order.engineReservationId() == null) {
            return Mono.empty();
        }
        return activities.find(order.organizationId())
                .flatMap(activity -> release(activity, order))
                .onErrorResume(EngineUnavailable.class, e -> Mono.empty());
    }

    private static BusinessException moved() {
        return new BusinessException("Cette demande a changé entre-temps. Rechargez la page pour voir où elle en est.",
                HttpStatus.CONFLICT, "ORDER_MOVED");
    }

    private static NotFoundException missing() {
        return new NotFoundException("Demande introuvable");
    }

    // ==================== Lectures de l'entreprise ====================

    public Mono<Order> find(UUID orderId) {
        return orders.find(orderId).switchIfEmpty(Mono.error(OrderService::missing));
    }

    public Mono<PageResponse<Order>> ofBusiness(UUID organizationId, List<OrderStatus> statuses, OrderKind kind,
                                                boolean bySlot, int page, int size) {
        return orders.ofBusiness(organizationId, statuses == null ? Set.of() : Set.copyOf(statuses),
                kind, bySlot, page, size);
    }

    public Mono<OrderRepository.Summary> summary(UUID organizationId) {
        return orders.summary(organizationId, zone);
    }
}
