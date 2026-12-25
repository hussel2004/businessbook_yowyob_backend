package com.businessbook.backend.application.order;

import com.businessbook.backend.adapter.in.web.dto.PageResponse;
import com.businessbook.backend.application.activity.OrderKind;
import com.businessbook.backend.application.order.Order.Party;
import com.businessbook.backend.infrastructure.engine.BusinessCoreClient.Details;
import com.businessbook.backend.infrastructure.engine.BusinessCoreClient.EffetDeRegle;
import com.businessbook.backend.infrastructure.engine.BusinessCoreClient.Resultat;
import io.r2dbc.spi.Readable;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.r2dbc.core.DatabaseClient.GenericExecuteSpec;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Table {@code customer_order}. Chaque changement d'état vérifie que la demande n'a pas bougé depuis sa lecture :
 * deux employés, ou un employé et le client, peuvent agir en même temps.
 */
@Component
@RequiredArgsConstructor
public class OrderRepository {

    private static final String LECTURE = """
            SELECT c.*, o.long_name, o.slug, o.logo_url, g.name AS agency_name
            FROM customer_order c
            JOIN organization o ON o.id = c.organization_id
            LEFT JOIN agency g ON g.id = c.agency_id
            """;

    private final DatabaseClient databaseClient;

    // ==================== Lecture ====================

    public Mono<Order> find(UUID id) {
        return databaseClient.sql(LECTURE + " WHERE c.id = :id").bind("id", id).map(OrderRepository::lire).one();
    }

    public Mono<PageResponse<Order>> ofCustomer(UUID customerId, int page, int size) {
        return page(" WHERE c.customer_id = :client", Map.of("client", customerId), "c.created_at DESC", page, size);
    }

    /**
     * Demandes confirmées par le moteur ; celles encore en cours d'envoi, ou jamais abouties, ne concernent que
     * le client.
     *
     * @param statuses vide = tous
     * @param kind     null = toutes
     * @param bySlot   trié par heure de rendez-vous
     */
    public Mono<PageResponse<Order>> ofBusiness(UUID organizationId, Set<OrderStatus> statuses, OrderKind kind,
                                                boolean bySlot, int page, int size) {
        String filtre = " WHERE c.organization_id = :entreprise AND c.engine_trace_id IS NOT NULL"
                + (statuses.isEmpty() ? "" : " AND c.status IN (:etats)")
                + (kind == null ? "" : " AND c.kind = :sorte");
        Map<String, Object> parametres = new HashMap<>(Map.of("entreprise", organizationId));
        if (!statuses.isEmpty()) {
            parametres.put("etats", statuses.stream().map(Enum::name).toList());
        }
        if (kind != null) {
            parametres.put("sorte", kind.name());
        }
        return page(filtre, parametres, bySlot ? "c.slot_start NULLS LAST, c.created_at" : "c.created_at DESC", page, size);
    }

    private Mono<PageResponse<Order>> page(String filtre, Map<String, Object> parametres, String tri, int page, int size) {
        int taille = Math.min(Math.max(size, 1), 100);
        int numero = Math.max(page, 0);
        Map<String, Object> avecPage = new HashMap<>(parametres);
        avecPage.put("taille", taille);
        avecPage.put("decalage", (long) numero * taille);
        return Mono.zip(
                        databaseClient.sql(LECTURE + filtre + " ORDER BY " + tri + " LIMIT :taille OFFSET :decalage")
                                .bindValues(avecPage).map(OrderRepository::lire).all().collectList(),
                        databaseClient.sql("SELECT COUNT(*) AS nombre FROM customer_order c" + filtre)
                                .bindValues(parametres).map(r -> nombre(r, "nombre")).one())
                .map(r -> new PageResponse<>(r.getT1(), numero, taille, r.getT2(),
                        (int) Math.ceil((double) r.getT2() / taille)));
    }

    /**
     * @param toHandle       l'entreprise doit répondre
     * @param waiting        le client doit répondre à un devis
     * @param accepted       acceptées, pas encore terminées
     * @param bookingsToday  rendez-vous acceptés aujourd'hui
     * @param completedMonth terminées ce mois-ci, pour {@code amountMonth}
     */
    public record Summary(long toHandle, long waiting, long accepted, long bookingsToday, long completedMonth,
                          BigDecimal amountMonth) {
    }

    public Mono<Summary> summary(UUID organizationId, ZoneId zone) {
        return databaseClient.sql("""
                        SELECT COUNT(*) FILTER (WHERE status = 'PENDING') AS a_traiter,
                               COUNT(*) FILTER (WHERE status = 'QUOTED') AS en_attente,
                               COUNT(*) FILTER (WHERE status = 'ACCEPTED') AS acceptees,
                               COUNT(*) FILTER (WHERE status = 'ACCEPTED' AND CAST(slot_start AT TIME ZONE :zone AS date)
                                    = CAST(NOW() AT TIME ZONE :zone AS date)) AS aujourdhui,
                               COUNT(*) FILTER (WHERE status = 'COMPLETED' AND updated_at >= DATE_TRUNC('month', NOW())) AS terminees,
                               COALESCE(SUM(amount) FILTER (WHERE status = 'COMPLETED' AND updated_at >= DATE_TRUNC('month', NOW())), 0) AS montant
                        FROM customer_order WHERE organization_id = :id""")
                .bind("zone", zone.getId()).bind("id", organizationId)
                .map(r -> new Summary(nombre(r, "a_traiter"), nombre(r, "en_attente"), nombre(r, "acceptees"),
                        nombre(r, "aujourdhui"), nombre(r, "terminees"), r.get("montant", BigDecimal.class)))
                .one();
    }

    /** Demandes de ce client auxquelles l'entreprise n'a pas fini de répondre. */
    public Mono<Long> waiting(UUID organizationId, UUID customerId) {
        return databaseClient.sql("""
                        SELECT COUNT(*) AS nombre FROM customer_order
                        WHERE organization_id = :entreprise AND customer_id = :client
                          AND status IN ('PROCESSING', 'PENDING', 'QUOTED')""")
                .bind("entreprise", organizationId).bind("client", customerId)
                .map(r -> nombre(r, "nombre")).one();
    }

    /** Vrai si ce client a déjà été servi par cette entreprise : c'est ce que dit « client vérifié » sur un avis. */
    public Mono<Boolean> served(UUID organizationId, UUID customerId) {
        return databaseClient.sql("""
                        SELECT 1 FROM customer_order
                        WHERE organization_id = :entreprise AND customer_id = :client AND status = 'COMPLETED' LIMIT 1""")
                .bind("entreprise", organizationId).bind("client", customerId)
                .fetch().first().hasElement();
    }

    public Mono<Boolean> agencyBelongsTo(UUID agencyId, UUID organizationId) {
        return databaseClient.sql("""
                        SELECT 1 FROM agency WHERE id = :agence AND organization_id = :entreprise AND deleted_at IS NULL""")
                .bind("agence", agencyId).bind("entreprise", organizationId)
                .fetch().first().hasElement();
    }

    // ==================== Écriture ====================

    public Mono<Void> insert(Order o) {
        GenericExecuteSpec requete = databaseClient.sql("""
                        INSERT INTO customer_order (id, reference, organization_id, customer_id, kind, status, agency_id, service_id,
                            service_name, duration_minutes, quantity, unit_price, slot_start, customer_name, customer_phone, note)
                        VALUES (:id, :reference, :entreprise, :client, :sorte, 'PROCESSING', :agence, :service,
                            :nomService, :duree, :quantite, :prix, :debut, :nom, :telephone, :note)""")
                .bind("id", o.id()).bind("reference", o.reference()).bind("entreprise", o.organizationId())
                .bind("client", o.customerId()).bind("sorte", o.kind().name()).bind("quantite", o.quantity())
                .bind("nom", o.customerName()).bind("telephone", o.customerPhone());
        requete = lier(requete, "agence", o.agencyId(), UUID.class);
        requete = lier(requete, "service", o.serviceId(), UUID.class);
        requete = lier(requete, "nomService", o.serviceName(), String.class);
        requete = lier(requete, "duree", o.durationMinutes(), Integer.class);
        requete = lier(requete, "prix", o.unitPrice(), BigDecimal.class);
        requete = lier(requete, "debut", date(o.slotStart()), OffsetDateTime.class);
        return lier(requete, "note", o.note(), String.class).then();
    }

    /** Le moteur a refusé dès le premier envoi : le client voit l'erreur, il ne reste rien à suivre. */
    public Mono<Void> discard(UUID id) {
        return databaseClient.sql("DELETE FROM customer_order WHERE id = :id AND status = 'PROCESSING'")
                .bind("id", id).then();
    }

    /**
     * Enregistre la réponse du moteur.
     *
     * @return faux si la demande n'attendait plus de réponse ; ses références sont alors gardées quand même,
     * pour pouvoir rendre le créneau
     */
    public Mono<Boolean> confirm(UUID id, Resultat resultat) {
        Details d = resultat.details() == null
                ? new Details(null, null, null, null, null, null, null, null, null) : resultat.details();
        String notes = d.regles() == null ? null : d.regles().stream().map(EffetDeRegle::message)
                .filter(m -> m != null && !m.isBlank()).collect(Collectors.joining("\n"));
        GenericExecuteSpec requete = databaseClient.sql("""
                        UPDATE customer_order SET status = 'PENDING', unit_price = COALESCE(:prix, unit_price),
                            amount_before_discount = :avant, discount_percent = :remise, amount = :montant,
                            currency = COALESCE(:devise, currency), slot_start = COALESCE(:debut, slot_start), slot_end = :fin,
                            engine_trace_id = :trace, engine_reservation_id = :reservation, engine_notes = :notes,
                            kernel_transaction_id = :transaction, updated_at = NOW()
                        WHERE id = :id AND status = 'PROCESSING'""").bind("id", id);
        requete = lier(requete, "prix", d.prixUnitaire(), BigDecimal.class);
        requete = lier(requete, "avant", d.montantAvantRemise(), BigDecimal.class);
        requete = lier(requete, "remise", d.remisePourcent(), BigDecimal.class);
        requete = lier(requete, "montant", d.montant(), BigDecimal.class);
        requete = lier(requete, "devise", d.devise(), String.class);
        requete = lier(requete, "debut", d.creneau() == null ? null : OffsetDateTime.parse(d.creneau()), OffsetDateTime.class);
        requete = lier(requete, "fin", d.creneauFin() == null ? null : OffsetDateTime.parse(d.creneauFin()), OffsetDateTime.class);
        requete = lier(requete, "trace", resultat.traceId(), UUID.class);
        requete = lier(requete, "reservation", d.reservationId(), UUID.class);
        requete = lier(requete, "notes", notes == null || notes.isBlank() ? null : notes, String.class);
        requete = lier(requete, "transaction", resultat.transactionId(), UUID.class);
        return requete.fetch().rowsUpdated().flatMap(lignes -> lignes > 0 ? Mono.just(true)
                : lier(databaseClient.sql("UPDATE customer_order SET engine_reservation_id = :reservation WHERE id = :id")
                .bind("id", id), "reservation", d.reservationId(), UUID.class).then().thenReturn(false));
    }

    /**
     * Fait passer la demande à un autre état, si elle n'a pas changé depuis sa lecture. Refuser ou annuler une
     * réservation marque son créneau « à rendre » dans la même écriture.
     */
    public Mono<Boolean> move(Order lue, OrderStatus to, String message, Party cancelledBy) {
        boolean rendre = lue.kind() == OrderKind.BOOKING && (to == OrderStatus.REJECTED || to == OrderStatus.CANCELLED);
        GenericExecuteSpec requete = databaseClient.sql("""
                        UPDATE customer_order SET status = :vers, business_message = COALESCE(:message, business_message),
                            cancelled_by = :par, slot_release_pending = :rendre, updated_at = NOW()
                        WHERE id = :id AND status = :depuis AND updated_at = :vue""")
                .bind("vers", to.name()).bind("rendre", rendre)
                .bind("id", lue.id()).bind("depuis", lue.status().name()).bind("vue", date(lue.updatedAt()));
        requete = lier(requete, "message", message, String.class);
        return lier(requete, "par", cancelledBy == null ? null : cancelledBy.name(), String.class)
                .fetch().rowsUpdated().map(lignes -> lignes > 0);
    }

    public Mono<Boolean> quote(Order lue, BigDecimal amount, String message) {
        return lier(databaseClient.sql("""
                        UPDATE customer_order SET status = 'QUOTED', amount = :montant, business_message = :message, updated_at = NOW()
                        WHERE id = :id AND status = :depuis AND updated_at = :vue""")
                .bind("montant", amount).bind("id", lue.id()).bind("depuis", lue.status().name())
                .bind("vue", date(lue.updatedAt())), "message", message, String.class)
                .fetch().rowsUpdated().map(lignes -> lignes > 0);
    }

    /** Une demande restée sans réponse du moteur n'aboutira pas. {@code reason} null : il n'a jamais répondu. */
    public Mono<Boolean> fail(Order lue, String reason) {
        boolean rendre = reason == null && lue.kind() == OrderKind.BOOKING;
        return lier(databaseClient.sql("""
                        UPDATE customer_order SET status = 'FAILED', engine_notes = :raison, slot_release_pending = :rendre, updated_at = NOW()
                        WHERE id = :id AND status = 'PROCESSING'""").bind("id", lue.id()).bind("rendre", rendre),
                "raison", reason, String.class)
                .fetch().rowsUpdated().map(lignes -> lignes > 0);
    }

    public Mono<Void> slotReleased(UUID id) {
        return databaseClient.sql("UPDATE customer_order SET slot_release_pending = FALSE WHERE id = :id")
                .bind("id", id).then();
    }

    /** L'avis déjà laissé par ce client devient celui d'un « client vérifié ». */
    public Mono<Void> verifyReviews(UUID organizationId, UUID customerId) {
        return databaseClient.sql("""
                        UPDATE review SET is_verified_purchase = TRUE
                        WHERE LOWER(reviewable_type) = 'organization' AND reviewable_id = :entreprise AND author_id = :client""")
                .bind("entreprise", organizationId).bind("client", customerId).then();
    }

    // ==================== Reprise ====================

    /** Demandes dont le moteur n'a pas confirmé l'issue. Les plus récentes sont encore en cours d'envoi. */
    public Flux<Order> unanswered() {
        return databaseClient.sql(LECTURE + """
                         WHERE c.status = 'PROCESSING' AND c.created_at < NOW() - INTERVAL '30 seconds'
                        ORDER BY c.created_at LIMIT 100""").map(OrderRepository::lire).all();
    }

    public Flux<Order> slotsToRelease() {
        return databaseClient.sql(LECTURE + " WHERE c.slot_release_pending ORDER BY c.updated_at LIMIT 100")
                .map(OrderRepository::lire).all();
    }

    /** Réservations que l'entreprise a laissées sans réponse jusqu'à l'heure du rendez-vous. */
    public Flux<Order> missed() {
        return databaseClient.sql(LECTURE + """
                         WHERE c.kind = 'BOOKING' AND c.status = 'PENDING' AND c.slot_start < NOW()
                        ORDER BY c.slot_start LIMIT 100""").map(OrderRepository::lire).all();
    }

    // ==================== Outils ====================

    private static Order lire(Readable r) {
        String par = r.get("cancelled_by", String.class);
        String notes = r.get("engine_notes", String.class);
        return Order.builder()
                .id(r.get("id", UUID.class)).reference(r.get("reference", String.class))
                .organizationId(r.get("organization_id", UUID.class)).organizationName(r.get("long_name", String.class))
                .organizationSlug(r.get("slug", String.class)).organizationLogoUrl(r.get("logo_url", String.class))
                .customerId(r.get("customer_id", UUID.class))
                .kind(OrderKind.valueOf(r.get("kind", String.class))).status(OrderStatus.valueOf(r.get("status", String.class)))
                .agencyId(r.get("agency_id", UUID.class)).agencyName(r.get("agency_name", String.class))
                .serviceId(r.get("service_id", UUID.class)).serviceName(r.get("service_name", String.class))
                .durationMinutes(r.get("duration_minutes", Integer.class)).quantity(r.get("quantity", Integer.class))
                .unitPrice(r.get("unit_price", BigDecimal.class))
                .amountBeforeDiscount(r.get("amount_before_discount", BigDecimal.class))
                .discountPercent(r.get("discount_percent", BigDecimal.class))
                .amount(r.get("amount", BigDecimal.class)).currency(r.get("currency", String.class))
                .slotStart(instant(r, "slot_start")).slotEnd(instant(r, "slot_end"))
                .customerName(r.get("customer_name", String.class)).customerPhone(r.get("customer_phone", String.class))
                .note(r.get("note", String.class)).businessMessage(r.get("business_message", String.class))
                .cancelledBy(par == null ? null : Party.valueOf(par))
                .engineTraceId(r.get("engine_trace_id", UUID.class))
                .engineReservationId(r.get("engine_reservation_id", UUID.class))
                .engineNotes(notes == null ? List.of() : notes.lines().toList())
                .kernelTransactionId(r.get("kernel_transaction_id", UUID.class))
                .slotReleasePending(Boolean.TRUE.equals(r.get("slot_release_pending", Boolean.class)))
                .createdAt(instant(r, "created_at")).updatedAt(instant(r, "updated_at"))
                .build();
    }

    private static GenericExecuteSpec lier(GenericExecuteSpec requete, String nom, Object valeur, Class<?> type) {
        return valeur == null ? requete.bindNull(nom, type) : requete.bind(nom, valeur);
    }

    private static OffsetDateTime date(Instant instant) {
        return instant == null ? null : instant.atOffset(ZoneOffset.UTC);
    }

    private static Instant instant(Readable r, String colonne) {
        OffsetDateTime valeur = r.get(colonne, OffsetDateTime.class);
        return valeur == null ? null : valeur.toInstant();
    }

    private static long nombre(Readable r, String colonne) {
        Number valeur = r.get(colonne, Number.class);
        return valeur == null ? 0 : valeur.longValue();
    }
}
