package com.businessbook.backend.application.activity;

import com.businessbook.backend.infrastructure.engine.BusinessCoreClient.Adresse;
import io.r2dbc.spi.Readable;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/** Lien entre les entreprises de l'annuaire et leurs applications Business Core. */
@Component
@RequiredArgsConstructor
public class ActivityRepository {

    private final DatabaseClient databaseClient;

    /**
     * Entreprise vue par le pont.
     *
     * @param kernelTenantId espace kernel du propriétaire, connu dès sa première visite
     * @param open           ni supprimée ni suspendue
     */
    public record Business(UUID id, String name, String slug, UUID ownerId, UUID kernelOrgId, UUID kernelTenantId,
                           boolean open) {
    }

    public Mono<Business> business(UUID organizationId) {
        return databaseClient.sql("""
                        SELECT id, long_name, slug, owner_id, kernel_org_id, kernel_tenant_id,
                               COALESCE(status, '') <> 'suspended' AS ouverte
                        FROM organization WHERE id = :id AND deleted_at IS NULL""")
                .bind("id", organizationId)
                .map(r -> new Business(r.get("id", UUID.class), r.get("long_name", String.class),
                        r.get("slug", String.class), r.get("owner_id", UUID.class), r.get("kernel_org_id", UUID.class),
                        r.get("kernel_tenant_id", UUID.class), vrai(r, "ouverte")))
                .one();
    }

    /** Le jeton du propriétaire donne son espace kernel ; on le garde pour lire ses applications sans lui. */
    public Mono<Void> rememberTenant(UUID ownerId, UUID tenantId) {
        return tenantId == null ? Mono.empty() : databaseClient.sql("""
                        UPDATE organization SET kernel_tenant_id = :tenant
                        WHERE owner_id = :owner AND kernel_tenant_id IS NULL AND kernel_org_id IS NOT NULL""")
                .bind("tenant", tenantId).bind("owner", ownerId).then();
    }

    // ==================== Activité ====================

    public Mono<Activity> find(UUID organizationId) {
        return databaseClient.sql("SELECT * FROM business_activation WHERE organization_id = :id")
                .bind("id", organizationId).map(ActivityRepository::lire).one();
    }

    /** Remplace une activité précédente de la même entreprise. */
    public Mono<Void> save(Activity a) {
        return databaseClient.sql("""
                        INSERT INTO business_activation (organization_id, engine_app_id, engine_tenant_id, template, template_name,
                                                         operations, open_days, open_booking, is_paused, catalog_pending, activated_at)
                        VALUES (:id, :app, :tenant, :template, :templateName, :operations, :days, :openBooking, :paused, :pending, :activatedAt)
                        ON CONFLICT (organization_id) DO UPDATE SET engine_app_id = EXCLUDED.engine_app_id,
                            engine_tenant_id = EXCLUDED.engine_tenant_id, template = EXCLUDED.template,
                            template_name = EXCLUDED.template_name, operations = EXCLUDED.operations,
                            open_days = EXCLUDED.open_days, open_booking = EXCLUDED.open_booking,
                            is_paused = EXCLUDED.is_paused, catalog_pending = EXCLUDED.catalog_pending,
                            activated_at = EXCLUDED.activated_at""")
                .bind("id", a.organizationId())
                .bind("app", a.engine().application()).bind("tenant", a.engine().tenant())
                .bind("template", a.template()).bind("templateName", a.templateName())
                .bind("operations", operations(a.kinds())).bind("days", jours(a.openDays()))
                .bind("openBooking", a.openBooking()).bind("paused", a.paused()).bind("pending", a.catalogPending())
                .bind("activatedAt", a.activatedAt().atOffset(ZoneOffset.UTC))
                .then();
    }

    /** Recopie ce que le moteur vient de dire : opérations et jours ont pu changer dans la console. */
    public Mono<Void> refresh(UUID organizationId, List<OrderKind> kinds, List<Integer> openDays, boolean paused) {
        return databaseClient.sql("""
                        UPDATE business_activation SET operations = :operations, open_days = :days, is_paused = :paused
                        WHERE organization_id = :id""")
                .bind("operations", operations(kinds)).bind("days", jours(openDays)).bind("paused", paused)
                .bind("id", organizationId).then();
    }

    public Mono<Void> pause(UUID organizationId, boolean paused) {
        return basculer("is_paused", organizationId, paused).then();
    }

    public Mono<Void> openBooking(UUID organizationId, boolean open) {
        return basculer("open_booking", organizationId, open).then();
    }

    /** @return faux si l'entreprise n'a pas d'activité */
    public Mono<Boolean> catalogPending(UUID organizationId, boolean pending) {
        return basculer("catalog_pending", organizationId, pending);
    }

    public Mono<Void> delete(UUID organizationId) {
        return databaseClient.sql("DELETE FROM business_activation WHERE organization_id = :id")
                .bind("id", organizationId).then();
    }

    /** Activités dont des services restent à envoyer. */
    public Flux<Activity> withPendingCatalog() {
        return databaseClient.sql("SELECT * FROM business_activation WHERE catalog_pending ORDER BY activated_at LIMIT 100")
                .map(ActivityRepository::lire).all();
    }

    /** Demandes que l'entreprise doit encore mener à leur terme. */
    public Mono<Long> openOrders(UUID organizationId) {
        return databaseClient.sql("""
                        SELECT COUNT(*) AS nombre FROM customer_order
                        WHERE organization_id = :id AND status IN ('PROCESSING', 'PENDING', 'QUOTED', 'ACCEPTED')""")
                .bind("id", organizationId).map(r -> r.get("nombre", Long.class)).one();
    }

    /** @param colonne nom fixe écrit dans cette classe, jamais une saisie */
    private Mono<Boolean> basculer(String colonne, UUID organizationId, boolean valeur) {
        return databaseClient.sql("UPDATE business_activation SET " + colonne + " = :valeur WHERE organization_id = :id")
                .bind("valeur", valeur).bind("id", organizationId)
                .fetch().rowsUpdated().map(lignes -> lignes > 0);
    }

    private static Activity lire(Readable r) {
        return new Activity(r.get("organization_id", UUID.class),
                new Adresse(r.get("engine_app_id", UUID.class), r.get("engine_tenant_id", UUID.class)),
                r.get("template", String.class), r.get("template_name", String.class),
                liste(r, "operations").stream().map(OrderKind::ofOperation).flatMap(Optional::stream).toList(),
                liste(r, "open_days").stream().map(Integer::valueOf).toList(),
                vrai(r, "open_booking"), vrai(r, "is_paused"), vrai(r, "catalog_pending"), instant(r, "activated_at"));
    }

    private static List<String> liste(Readable r, String colonne) {
        String valeur = r.get(colonne, String.class);
        return valeur == null || valeur.isBlank() ? List.of() : Arrays.asList(valeur.split(","));
    }

    private static String operations(List<OrderKind> kinds) {
        return kinds.stream().map(OrderKind::operation).collect(Collectors.joining(","));
    }

    private static String jours(List<Integer> jours) {
        return jours.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    private static Instant instant(Readable r, String colonne) {
        OffsetDateTime valeur = r.get(colonne, OffsetDateTime.class);
        return valeur == null ? null : valeur.toInstant();
    }

    private static boolean vrai(Readable r, String colonne) {
        return Boolean.TRUE.equals(r.get(colonne, Boolean.class));
    }
}
