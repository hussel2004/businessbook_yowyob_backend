package com.businessbook.backend.infrastructure.security;

import com.businessbook.backend.infrastructure.security.OrganizationAccess.Droit;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.PathContainer;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;

/**
 * Garde unique des objets appartenant à une entreprise.
 *
 * <p>Les tables de l'annuaire n'ont pas de cloisonnement en base : sans cette garde, tout utilisateur
 * connecté pouvait modifier le service, la promotion ou les messages d'une autre entreprise. La table
 * {@link #REGLES} se lit de haut en bas, la première règle qui correspond s'applique. Une écriture sous
 * {@code /api/organizations/{id}/…} est refusée par défaut, donc une route ajoutée plus tard est
 * protégée sans y penser.
 */
public class OrganizationAccessFilter implements WebFilter {

    /** Où trouver l'entreprise propriétaire de l'objet désigné par l'identifiant de l'URL. */
    enum Cible {
        LIBRE(null),
        ADMIN(null),
        ORGANISATION("SELECT CAST(:id AS uuid) AS org"),
        SERVICE("SELECT organization_id AS org FROM service WHERE id = :id"),
        PROMOTION("SELECT organization_id AS org FROM promotion WHERE id = :id"),
        POST_ENTREPRISE("SELECT organization_id AS org FROM post WHERE id = :id"),
        MESSAGE("SELECT organization_id AS org FROM inquiry WHERE id = :id"),
        SUGGESTION("SELECT organization_id AS org FROM suggestion WHERE id = :id"),
        AGENCE("SELECT organization_id AS org FROM agency WHERE id = :id"),
        DOCUMENT("SELECT organization_id AS org FROM verification_document WHERE id = :id"),
        COMMANDE("SELECT organization_id AS org FROM customer_order WHERE id = :id"),
        AVIS("SELECT reviewable_id AS org FROM review WHERE id = :id AND LOWER(reviewable_type) = 'organization'"),
        MEDIA(proprietairePolymorphe("media", "mediable")),
        CONTACT(proprietairePolymorphe("contact_info", "contactable")),
        ADRESSE(proprietairePolymorphe("address", "addressable"));

        final String requete;

        Cible(String requete) {
            this.requete = requete;
        }

        private static String proprietairePolymorphe(String table, String prefixe) {
            return """
                    SELECT COALESCE(a.organization_id, x.%2$s_id) AS org FROM %1$s x
                    LEFT JOIN agency a ON a.id = x.%2$s_id AND LOWER(x.%2$s_type) = 'agency'
                    WHERE x.id = :id""".formatted(table, prefixe);
        }
    }

    record Regle(Set<HttpMethod> methodes, PathPattern chemin, Cible cible, Droit droit) {
    }

    private static final Set<HttpMethod> ECRITURE = Set.of(POST, PUT, PATCH, DELETE);
    private static final Set<HttpMethod> TOUT = Set.of(GET, POST, PUT, PATCH, DELETE);
    private static final Set<HttpMethod> LECTURE = Set.of(GET);

    static final List<Regle> REGLES = List.of(
            // Administration de la plateforme
            regle(TOUT, "/api/admin/**", Cible.ADMIN),
            regle(ECRITURE, "/api/search/reindex", Cible.ADMIN),
            regle(Set.of(DELETE), "/api/uploads/{category}/{filename}", Cible.ADMIN),

            // Actions ouvertes à un client sur l'entreprise d'un autre
            regle(Set.of(POST), "/api/organizations/{id}/reviews", Cible.LIBRE),
            regle(Set.of(POST), "/api/organizations/{id}/quick-rate", Cible.LIBRE),
            regle(Set.of(POST), "/api/organizations/{id}/inquiries", Cible.LIBRE),
            regle(Set.of(POST), "/api/organizations/{id}/suggestions", Cible.LIBRE),
            regle(Set.of(POST), "/api/organizations/{id}/orders", Cible.LIBRE),
            regle(Set.of(POST, DELETE), "/api/posts/{id}/like", Cible.LIBRE),
            regle(Set.of(POST), "/api/promotions/{id}/redeem", Cible.LIBRE),

            // Agences (elles vivent sous /organizations/agencies/{id})
            regle(ECRITURE, "/api/organizations/agencies/{id}/**", Cible.AGENCE),

            // Lectures réservées à l'entreprise
            regle(LECTURE, "/api/organizations/{id}/inquiries/**", Cible.ORGANISATION, Droit.TRAITER),
            regle(LECTURE, "/api/organizations/{id}/suggestions/**", Cible.ORGANISATION),
            regle(LECTURE, "/api/organizations/{id}/verification", Cible.ORGANISATION),
            regle(LECTURE, "/api/organizations/{id}/members", Cible.ORGANISATION, Droit.TRAITER),
            regle(LECTURE, "/api/organizations/{id}/ads", Cible.ORGANISATION),
            regle(LECTURE, "/api/organizations/{id}/boost", Cible.ORGANISATION),
            regle(LECTURE, "/api/organizations/{id}/reviews/manage", Cible.ORGANISATION),
            regle(LECTURE, "/api/organizations/{id}/orders/**", Cible.ORGANISATION, Droit.TRAITER),
            regle(LECTURE, "/api/organizations/{id}/activity/manage/**", Cible.ORGANISATION),
            regle(LECTURE, "/api/analytics/organizations/{id}/**", Cible.ORGANISATION),

            // Écritures sur l'entreprise : interdites par défaut
            regle(ECRITURE, "/api/organizations/{id}/members/**", Cible.ORGANISATION, Droit.GERER_EQUIPE),
            regle(ECRITURE, "/api/organizations/{id}/activity/activate", Cible.ORGANISATION, Droit.PROPRIETAIRE),
            regle(Set.of(DELETE), "/api/organizations/{id}/activity", Cible.ORGANISATION, Droit.PROPRIETAIRE),
            regle(Set.of(DELETE), "/api/organizations/{id}", Cible.ORGANISATION, Droit.PROPRIETAIRE),
            regle(ECRITURE, "/api/organizations/{id}/**", Cible.ORGANISATION),

            // Objets désignés par leur propre identifiant
            regle(ECRITURE, "/api/services/{id}", Cible.SERVICE),
            regle(ECRITURE, "/api/promotions/{id}/**", Cible.PROMOTION),
            regle(ECRITURE, "/api/posts/{id}/**", Cible.POST_ENTREPRISE),
            regle(ECRITURE, "/api/contacts/{id}", Cible.CONTACT),
            regle(ECRITURE, "/api/addresses/{id}", Cible.ADRESSE),
            // /media/reorder vérifie l'entreprise dans le contrôleur : elle est en paramètre, pas dans l'URL
            regle(Set.of(POST), "/api/media/reorder", Cible.LIBRE),
            regle(ECRITURE, "/api/media/{id}/**", Cible.MEDIA),
            regle(TOUT, "/api/inquiries/{id}/**", Cible.MESSAGE, Droit.TRAITER),
            regle(ECRITURE, "/api/suggestions/{id}/**", Cible.SUGGESTION),
            regle(TOUT, "/api/verification/{id}", Cible.DOCUMENT),
            regle(ECRITURE, "/api/reviews/{id}/respond", Cible.AVIS),
            // Le client agit sur sa propre demande, l'entreprise sur celles qu'elle a reçues
            regle(Set.of(POST), "/api/orders/{id}/cancel", Cible.LIBRE),
            regle(Set.of(POST), "/api/orders/{id}/accept-quote", Cible.LIBRE),
            regle(ECRITURE, "/api/orders/{id}/**", Cible.COMMANDE, Droit.TRAITER));

    private final OrganizationAccess access;
    private final DatabaseClient databaseClient;
    private final ObjectMapper objectMapper;

    public OrganizationAccessFilter(OrganizationAccess access, DatabaseClient databaseClient, ObjectMapper objectMapper) {
        this.access = access;
        this.databaseClient = databaseClient;
        this.objectMapper = objectMapper;
    }

    /** Pourquoi une demande est refusée ; {@code null} dans la chaîne signifie « accordée ». */
    private enum Refus {
        CONNEXION(HttpStatus.UNAUTHORIZED, "Connexion requise"),
        DROIT(HttpStatus.FORBIDDEN, "Vous n'avez pas le droit d'effectuer cette action"),
        SUSPENDU(HttpStatus.FORBIDDEN, "Votre compte est suspendu : vous pouvez consulter mais plus agir"),
        ABSENT(HttpStatus.NOT_FOUND, "Élément introuvable");

        final HttpStatus statut;
        final String message;

        Refus(HttpStatus statut, String message) {
            this.statut = statut;
            this.message = message;
        }
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        PathContainer chemin = exchange.getRequest().getPath().pathWithinApplication();
        HttpMethod methode = exchange.getRequest().getMethod();
        Regle trouvee = trouver(methode, chemin);
        Regle regle = trouvee == null || trouvee.cible() == Cible.LIBRE ? null : trouvee;
        // La connexion reste ouverte à un compte suspendu : il doit pouvoir lire le motif.
        boolean ecriture = ECRITURE.contains(methode) && !chemin.value().startsWith("/api/auth/");
        if (regle == null && !ecriture) {
            return chain.filter(exchange);
        }
        // Le verdict est calculé à part : la suite de la chaîne n'est appelée qu'une seule fois, et ses
        // propres erreurs ne peuvent pas être prises pour un refus.
        return ReactiveSecurityContextHolder.getContext()
                .map(contexte -> contexte.getAuthentication())
                .filter(auth -> auth != null && auth.getPrincipal() instanceof AuthenticatedUser)
                .map(auth -> (AuthenticatedUser) auth.getPrincipal())
                .flatMap(user -> verdict(user, regle, chemin, ecriture))
                // Anonyme : une route sans règle est déjà tranchée par SecurityConfig.
                .switchIfEmpty(Mono.fromSupplier(() -> Optional.ofNullable(regle == null ? null : Refus.CONNEXION)))
                .flatMap(refus -> refus.isEmpty() ? chain.filter(exchange) : refuser(exchange, refus.get()));
    }

    static Regle trouver(HttpMethod methode, PathContainer chemin) {
        return REGLES.stream()
                .filter(r -> r.methodes().contains(methode) && r.chemin().matches(chemin))
                .findFirst().orElse(null);
    }

    private Mono<Optional<Refus>> verdict(AuthenticatedUser user, Regle regle, PathContainer chemin, boolean ecriture) {
        Mono<Boolean> suspendu = ecriture ? access.suspendu(user.getId()) : Mono.just(false);
        return suspendu.flatMap(s -> s ? Mono.just(Optional.of(Refus.SUSPENDU))
                : regle == null ? Mono.just(Optional.<Refus>empty()) : droit(user, regle, chemin, ecriture));
    }

    private Mono<Optional<Refus>> droit(AuthenticatedUser user, Regle regle, PathContainer chemin, boolean ecriture) {
        if (user.isPlatformAdmin()) {
            return Mono.just(Optional.empty());
        }
        if (regle.cible() == Cible.ADMIN) {
            return Mono.just(Optional.of(Refus.DROIT));
        }
        UUID objet = identifiant(regle, chemin);
        if (objet == null) {
            // En lecture, le chemin peut être littéral (« /inquiries/sent ») : le contrôleur répond lui-même.
            // En écriture, un identifiant illisible est refusé.
            return Mono.just(ecriture ? Optional.of(Refus.ABSENT) : Optional.empty());
        }
        return databaseClient.sql(regle.cible().requete).bind("id", objet)
                .map((row, meta) -> row.get("org", UUID.class)).first()
                .flatMap(org -> access.autorise(user.getId(), org, regle.droit()))
                .map(ok -> ok ? Optional.<Refus>empty() : Optional.of(Refus.DROIT))
                .defaultIfEmpty(Optional.of(Refus.ABSENT));
    }

    /** Lit l'identifiant comme le fait Spring pour les contrôleurs, espaces autour compris. */
    static UUID identifiant(Regle regle, PathContainer chemin) {
        PathPattern.PathMatchInfo info = regle.chemin().matchAndExtract(chemin);
        try {
            return info == null ? null : UUID.fromString(info.getUriVariables().get("id").trim());
        } catch (IllegalArgumentException | NullPointerException e) {
            return null;
        }
    }

    private Mono<Void> refuser(ServerWebExchange exchange, Refus refus) {
        HttpStatus statut = refus.statut;
        ObjectNode corps = objectMapper.createObjectNode()
                .put("timestamp", Instant.now().toString())
                .put("status", statut.value())
                .put("error", statut.name())
                .put("message", refus.message)
                .put("path", exchange.getRequest().getPath().value());
        ServerHttpResponse reponse = exchange.getResponse();
        reponse.setStatusCode(statut);
        reponse.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        return reponse.writeWith(Mono.fromSupplier(() ->
                reponse.bufferFactory().wrap(corps.toString().getBytes(StandardCharsets.UTF_8))));
    }

    private static Regle regle(Set<HttpMethod> methodes, String chemin, Cible cible) {
        return regle(methodes, chemin, cible, Droit.EDITER);
    }

    private static Regle regle(Set<HttpMethod> methodes, String chemin, Cible cible, Droit droit) {
        return new Regle(methodes, PathPatternParser.defaultInstance.parse(chemin), cible, droit);
    }
}
