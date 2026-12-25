package com.businessbook.backend.adapter.in.web.dto;

import com.businessbook.backend.application.activity.OrderKind;
import com.businessbook.backend.application.order.Order;
import com.businessbook.backend.application.order.Order.Action;
import com.businessbook.backend.application.order.Order.Party;
import com.businessbook.backend.application.order.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Demande vue par le client ou par l'entreprise.
 *
 * @param actions      boutons à proposer à cette personne
 * @param notes        remarques du moteur : alertes de règles pour l'entreprise, raison d'un échec pour le client
 * @param sentToKernel vente enregistrée par le kernel Yowyob
 */
public record OrderResponse(UUID id, String reference, Party viewer, OrderKind kind, OrderStatus status,
                            Set<Action> actions, UUID organizationId, String organizationName, String organizationSlug,
                            String organizationLogoUrl, UUID agencyId, String agencyName, UUID serviceId,
                            String serviceName, Integer durationMinutes, int quantity, BigDecimal unitPrice,
                            BigDecimal amountBeforeDiscount, BigDecimal discountPercent, BigDecimal amount,
                            String currency, OffsetDateTime slotStart, OffsetDateTime slotEnd, String customerName,
                            String customerPhone, String note, String businessMessage, Party cancelledBy,
                            List<String> notes, boolean sentToKernel, Instant createdAt, Instant updatedAt) {

    public static OrderResponse of(Order o, Party viewer, ZoneId zone) {
        // Une alerte (« grosse commande ») est destinée à l'entreprise, pas à son client.
        boolean montrer = viewer == Party.BUSINESS || o.status() == OrderStatus.FAILED;
        return new OrderResponse(o.id(), o.reference(), viewer, o.kind(), o.status(), o.actions(viewer, Instant.now()),
                o.organizationId(), o.organizationName(), o.organizationSlug(), o.organizationLogoUrl(), o.agencyId(),
                o.agencyName(), o.serviceId(), o.serviceName(), o.durationMinutes(), o.quantity(), o.unitPrice(),
                o.amountBeforeDiscount(), o.discountPercent(), o.amount(), o.currency(), heure(o.slotStart(), zone),
                heure(o.slotEnd(), zone), o.customerName(), o.customerPhone(), o.note(), o.businessMessage(),
                o.cancelledBy(), montrer ? o.engineNotes() : List.of(), o.kernelTransactionId() != null, o.createdAt(),
                o.updatedAt());
    }

    private static OffsetDateTime heure(Instant instant, ZoneId zone) {
        return instant == null ? null : instant.atZone(zone).toOffsetDateTime();
    }
}
