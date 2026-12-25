package com.businessbook.backend.application.order;

import com.businessbook.backend.application.activity.OrderKind;
import com.businessbook.backend.application.notification.Notifier;
import com.businessbook.backend.domain.notification.model.Notification;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Ce que chacun lit dans ses notifications quand une demande avance. */
@Component
@RequiredArgsConstructor
public class OrderNotices {

    private static final DateTimeFormatter RENDEZ_VOUS = DateTimeFormatter.ofPattern("EEEE d MMMM 'à' HH'h'mm", Locale.FRENCH);

    private final Notifier notifier;

    @Value("${app.time-zone}")
    private ZoneId zone;

    public Mono<Void> received(Order o) {
        String titre = switch (o.kind()) {
            case ORDER -> "Nouvelle commande de ";
            case BOOKING -> "Nouvelle réservation de ";
            case QUOTE -> "Nouvelle demande de devis de ";
        };
        return equipe(o, Notification.TYPE_ORDER_RECEIVED, titre + o.customerName(), resume(o));
    }

    public Mono<Void> cancelledByCustomer(Order o) {
        return equipe(o, Notification.TYPE_ORDER_STATUS, o.customerName() + " a annulé sa " + nom(o), resume(o));
    }

    public Mono<Void> quoteAccepted(Order o) {
        return equipe(o, Notification.TYPE_ORDER_STATUS, o.customerName() + " a accepté votre devis", resume(o));
    }

    /** Prévient le client du nouvel état de sa demande. */
    public Mono<Void> customer(Order o) {
        String entreprise = o.organizationName();
        String motif = o.businessMessage() == null ? "" : " : " + o.businessMessage();
        return switch (o.status()) {
            case PENDING -> client(o, "Votre " + nom(o) + " est transmise", entreprise + " va vous répondre.");
            case QUOTED -> client(o, "Votre devis est prêt",
                    entreprise + " vous propose " + montant(o.amount()) + motif + ".");
            case ACCEPTED -> client(o, "Votre " + nom(o) + " est " + (o.kind() == OrderKind.BOOKING ? "confirmée" : "acceptée"),
                    entreprise + (o.slotStart() == null ? "" : ", " + heure(o.slotStart())) + motif + ".");
            case COMPLETED -> client(o, "Votre " + nom(o) + " est terminée",
                    "Partagez votre avis sur " + entreprise + " : il portera la mention « client vérifié ».");
            case REJECTED -> client(o, "Votre " + nom(o) + " est refusée", entreprise + motif + ".");
            case CANCELLED -> o.cancelledBy() == Order.Party.SYSTEM
                    ? client(o, "Votre " + nom(o) + " n'a pas reçu de réponse", entreprise + " n'a pas répondu avant l'heure prévue.")
                    : client(o, "Votre " + nom(o) + " est annulée", entreprise + motif + ".");
            case FAILED -> client(o, "Votre " + nom(o) + " n'a pas abouti",
                    o.engineNotes().isEmpty() ? "Le service de commande n'a pas répondu." : o.engineNotes().getFirst());
            case PROCESSING -> Mono.empty();
        };
    }

    private Mono<Void> equipe(Order o, String type, String titre, String texte) {
        return notifier.equipe(o.organizationId(), "/orders?order=" + o.id(),
                new Notifier.Message(type, titre, texte, "order", o.id()));
    }

    private Mono<Void> client(Order o, String titre, String texte) {
        return notifier.acteur(o.customerId(), "/orders?order=" + o.id(),
                new Notifier.Message(Notification.TYPE_ORDER_STATUS, titre, texte, "order", o.id()));
    }

    private static String nom(Order o) {
        return switch (o.kind()) {
            case ORDER -> "commande";
            case BOOKING -> "réservation";
            case QUOTE -> "demande de devis";
        };
    }

    /** « 2 × Coupe homme, lundi 28 décembre à 09h00, 12 000 FCFA ». */
    private String resume(Order o) {
        List<String> morceaux = new ArrayList<>();
        if (o.serviceName() != null) {
            morceaux.add(o.quantity() > 1 ? o.quantity() + " × " + o.serviceName() : o.serviceName());
        } else if (o.kind() == OrderKind.BOOKING) {
            morceaux.add(o.quantity() + (o.quantity() > 1 ? " personnes" : " personne"));
        }
        if (o.slotStart() != null) {
            morceaux.add(heure(o.slotStart()));
        }
        if (o.amount() != null) {
            morceaux.add(montant(o.amount()));
        }
        return morceaux.isEmpty() ? "Demande " + o.reference() : String.join(", ", morceaux);
    }

    private String heure(Instant instant) {
        return RENDEZ_VOUS.format(instant.atZone(zone));
    }

    static String montant(BigDecimal valeur) {
        return NumberFormat.getIntegerInstance(Locale.FRENCH).format(valeur) + " FCFA";
    }
}
