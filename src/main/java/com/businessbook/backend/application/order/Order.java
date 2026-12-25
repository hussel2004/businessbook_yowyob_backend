package com.businessbook.backend.application.order;

import com.businessbook.backend.application.activity.OrderKind;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Commande, réservation ou demande de devis.
 *
 * @param id                  choisi par le navigateur : c'est aussi la clé d'idempotence du moteur
 * @param unitPrice           prix vu par le client, puis prix appliqué par le moteur
 * @param businessMessage     dernier mot de l'entreprise : motif d'un refus, réponse à un devis
 * @param cancelledBy         CUSTOMER, BUSINESS, ou SYSTEM quand l'entreprise n'a pas répondu à temps
 * @param engineNotes         ce que les règles ont signalé, ou la raison d'un échec
 * @param kernelTransactionId vente enregistrée par le kernel ; null tant qu'il ne les accepte pas
 * @param slotReleasePending  le moteur tient peut-être encore un créneau à rendre
 */
@Builder(toBuilder = true)
public record Order(UUID id, String reference, UUID organizationId, String organizationName, String organizationSlug,
                    String organizationLogoUrl, UUID customerId, OrderKind kind, OrderStatus status, UUID agencyId,
                    String agencyName, UUID serviceId, String serviceName, Integer durationMinutes, int quantity,
                    BigDecimal unitPrice, BigDecimal amountBeforeDiscount, BigDecimal discountPercent, BigDecimal amount,
                    String currency, Instant slotStart, Instant slotEnd, String customerName, String customerPhone,
                    String note, String businessMessage, Party cancelledBy, UUID engineTraceId, UUID engineReservationId,
                    List<String> engineNotes, UUID kernelTransactionId, boolean slotReleasePending, Instant createdAt,
                    Instant updatedAt) {

    public enum Party {CUSTOMER, BUSINESS, SYSTEM}

    public enum Action {ACCEPT, REJECT, QUOTE, ACCEPT_QUOTE, COMPLETE, CANCEL}

    /** Ce que cette personne peut faire maintenant. Le site affiche ces boutons, le serveur vérifie les mêmes. */
    public Set<Action> actions(Party viewer, Instant now) {
        boolean booking = kind == OrderKind.BOOKING;
        boolean started = booking && slotStart != null && !slotStart.isAfter(now);
        Set<Action> actions = EnumSet.noneOf(Action.class);
        if (viewer == Party.CUSTOMER) {
            if (status == OrderStatus.QUOTED) {
                actions.add(Action.ACCEPT_QUOTE);
            }
            // Une commande acceptée est en préparation : le client passe par l'entreprise pour l'annuler.
            if (Set.of(OrderStatus.PROCESSING, OrderStatus.PENDING, OrderStatus.QUOTED).contains(status)
                    || status == OrderStatus.ACCEPTED && booking && !started) {
                actions.add(Action.CANCEL);
            }
            return actions;
        }
        switch (status) {
            case PENDING -> {
                actions.add(Action.REJECT);
                if (kind == OrderKind.QUOTE) {
                    actions.add(Action.QUOTE);
                } else if (!started) {
                    actions.add(Action.ACCEPT);
                }
            }
            case QUOTED -> {
                actions.add(Action.QUOTE);
                actions.add(Action.CANCEL);
            }
            case ACCEPTED -> {
                actions.add(Action.CANCEL);
                if (!booking || started) {
                    actions.add(Action.COMPLETE);
                }
            }
            default -> {
            }
        }
        return actions;
    }
}
