package com.businessbook.backend.application.activity;

import com.businessbook.backend.domain.service.model.Service;
import com.businessbook.backend.infrastructure.engine.BusinessCoreClient.Adresse;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Activité ouverte par une entreprise : son application dans Business Core, et ce que le site doit savoir pour
 * proposer les bons boutons sans interroger le moteur à chaque visite.
 *
 * @param kinds          demandes possibles, celle par défaut du modèle d'abord
 * @param openDays       jours où l'on peut réserver, 1 = lundi
 * @param catalogPending des services n'ont pas encore été envoyés au moteur
 */
public record Activity(UUID organizationId, Adresse engine, String template, String templateName,
                       List<OrderKind> kinds, List<Integer> openDays, boolean openBooking, boolean paused,
                       boolean catalogPending, Instant activatedAt) {

    /** Valeur de {@code service.order_mode} pour un service seulement présenté. */
    public static final String DISPLAY_ONLY = "NONE";

    public boolean offers(OrderKind kind) {
        return kinds.contains(kind);
    }

    /** Réserver sans choisir de service : une table de restaurant. */
    public boolean bookableWithoutService() {
        return openBooking && offers(OrderKind.BOOKING);
    }

    /**
     * Comment un client obtient ce service ; vide s'il est seulement présenté. Le choix du commerçant passe
     * d'abord. On ne commande que ce qui a un prix : à défaut, on propose un devis si l'activité en fait.
     */
    public Optional<OrderKind> kindOf(Service service) {
        String choice = service.getOrderMode();
        if (DISPLAY_ONLY.equals(choice) || Boolean.FALSE.equals(service.getIsActive())) {
            return Optional.empty();
        }
        Optional<OrderKind> wanted = kinds.stream().filter(k -> k.name().equals(choice)).findFirst()
                .or(() -> automatic(service));
        if (wanted.filter(k -> k == OrderKind.ORDER).isEmpty() || service.unitPrice().isPresent()) {
            return wanted;
        }
        return offers(OrderKind.QUOTE) ? Optional.of(OrderKind.QUOTE) : Optional.empty();
    }

    /** Une durée et un prix ferme annoncent un rendez-vous ; sinon c'est la demande par défaut du modèle. */
    private Optional<OrderKind> automatic(Service service) {
        boolean timed = service.getDurationMinutes() != null && service.getDurationMinutes() > 0;
        return timed && service.unitPrice().isPresent() && offers(OrderKind.BOOKING)
                ? Optional.of(OrderKind.BOOKING) : kinds.stream().findFirst();
    }
}
