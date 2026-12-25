package com.businessbook.backend.application.order;

import java.util.EnumSet;
import java.util.Set;

/** Vie d'une demande. */
public enum OrderStatus {
    /** Envoyée au moteur, réponse pas encore reçue. */
    PROCESSING,
    /** Acceptée par le moteur, l'entreprise doit répondre. */
    PENDING,
    /** L'entreprise a proposé un prix, le client doit répondre. */
    QUOTED,
    ACCEPTED,
    COMPLETED,
    REJECTED,
    CANCELLED,
    /** Le moteur a finalement refusé une demande restée sans réponse. */
    FAILED;

    /** Une partie attend encore quelque chose de l'autre. */
    public static final Set<OrderStatus> OPEN = EnumSet.of(PROCESSING, PENDING, QUOTED, ACCEPTED);
}
