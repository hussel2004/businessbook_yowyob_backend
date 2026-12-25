package com.businessbook.backend.infrastructure.engine;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.netty.channel.ChannelOption;
import io.netty.resolver.DefaultAddressResolverGroup;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Dialogue avec Business Core, le moteur qui chiffre les commandes, applique les règles et tient les agendas.
 *
 * <p>Deux sortes d'échec, à ne jamais confondre : {@link EngineRefusal} (réponse claire, rien n'a été fait) et
 * {@link EngineUnavailable} (issue inconnue). Les noms de champs français sont ceux de l'API Business Core.
 */
@Slf4j
@Component
@EnableConfigurationProperties(EngineProperties.class)
public class BusinessCoreClient {

    private static final Duration DELAI = Duration.ofSeconds(12);
    /** Taille maximale d'un envoi de catalogue acceptée par le moteur. */
    private static final int ARTICLES_PAR_ENVOI = 500;

    private final EngineProperties properties;
    private final WebClient http;

    public BusinessCoreClient(EngineProperties properties, WebClient.Builder builder) {
        this.properties = properties;
        this.http = builder.baseUrl(properties.baseUrl())
                .clientConnector(new ReactorClientHttpConnector(HttpClient.create()
                        .resolver(DefaultAddressResolverGroup.INSTANCE)
                        .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 3_000)
                        .responseTimeout(DELAI)))
                .build();
    }

    // ==================== Messages échangés ====================

    /** Application du commerçant dans le moteur, et espace dans lequel elle vit. */
    public record Adresse(UUID application, UUID tenant) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Modele(String code, String nom, String description, List<String> operations) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Plage(int jour, String debut, String fin, int pasMinutes, int places) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Regle(UUID id, String type, String operation, BigDecimal seuil, BigDecimal remise, String condition) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Activite(UUID id, UUID tenantId, UUID organizationId, String nom, String modele, String modeleNom,
                           String cycleVie, List<String> operations, List<Regle> regles, List<Plage> agenda,
                           UUID typeId, int versionNumero, Instant activeeLe) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Article(UUID id, String nom, String formePrix, BigDecimal prix) {
    }

    /** Dates laissées en texte : elles portent le décalage horaire du commerçant, qu'un parseur effacerait. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Creneau(String debut, String fin, int placesLibres) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Resultat(String statut, UUID transactionId, UUID traceId, Details details) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Details(BigDecimal prixUnitaire, BigDecimal montant, BigDecimal montantAvantRemise,
                          BigDecimal remisePourcent, String devise, UUID reservationId, String creneau,
                          String creneauFin, List<EffetDeRegle> regles) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EffetDeRegle(String effet, String message) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Trace(UUID id, String operationNom, UUID transactionKernelId, String statut, String messageErreur,
                        Instant creeLe, Details details) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ApplicationPublique(UUID id, String nom, String description, String logoUrl, String couleur,
                                      String siteWebUrl, String supportEmail) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Probleme(String detail, String violatedRule) {
    }

    // ==================== Ouverture ====================

    public boolean configured() {
        return properties.configured();
    }

    public Mono<List<Modele>> modeles(UUID tenant) {
        return lire(tenant, "/v1/platform/templates", new ParameterizedTypeReference<>() {
        });
    }

    /** Ouvre l'activité avec la session du commerçant : le kernel confirme que l'organisation est à lui. */
    public Mono<Activite> activer(String jeton, UUID organisationKernel, String nom, String modele) {
        return proteger(http.post().uri("/v1/activations")
                .headers(h -> h.setBearerAuth(jeton))
                .bodyValue(Map.of("organizationId", organisationKernel, "nom", nom, "modele", modele))
                .retrieve().bodyToMono(Activite.class));
    }

    // ==================== Vie de l'activité ====================

    public Mono<Activite> activite(Adresse a) {
        return proteger(requete(HttpMethod.GET, a.tenant(), chemin(a, "")).retrieve().bodyToMono(Activite.class));
    }

    public Mono<Void> mettreEnPause(Adresse a, boolean pause) {
        return envoyer(a, HttpMethod.PUT, "/lifecycle", Map.of("cycleVie", pause ? "SUSPENDUE" : "ACTIVE"));
    }

    public Mono<Void> fermer(Adresse a) {
        return envoyer(a, HttpMethod.DELETE, "", null);
    }

    public Mono<Void> envoyerCatalogue(Adresse a, List<Article> articles) {
        return Flux.fromIterable(articles).buffer(ARTICLES_PAR_ENVOI)
                .concatMap(lot -> envoyer(a, HttpMethod.PUT, "/offers", Map.of("articles", lot))).then();
    }

    public Mono<Void> retirerArticle(Adresse a, UUID article) {
        return envoyer(a, HttpMethod.DELETE, "/offers/" + article, null);
    }

    public Mono<List<Plage>> definirAgenda(Adresse a, List<Plage> plages) {
        return proteger(requete(HttpMethod.PUT, a.tenant(), chemin(a, "/schedule")).bodyValue(Map.of("plages", plages))
                .retrieve().bodyToMono(new ParameterizedTypeReference<>() {
                }));
    }

    public Mono<List<Creneau>> creneaux(Adresse a, LocalDate jour, Integer dureeMinutes) {
        return lire(a.tenant(), chemin(a, "/slots?date=" + jour + (dureeMinutes == null ? "" : "&duree=" + dureeMinutes)),
                new ParameterizedTypeReference<>() {
                });
    }

    public Mono<Regle> ajouterRegle(Adresse a, Map<String, Object> regle) {
        return proteger(requete(HttpMethod.POST, a.tenant(), chemin(a, "/rules")).bodyValue(regle)
                .retrieve().bodyToMono(Regle.class));
    }

    public Mono<Void> supprimerRegle(Adresse a, UUID regle) {
        return envoyer(a, HttpMethod.DELETE, "/rules/" + regle, null);
    }

    public Mono<List<Trace>> traces(Adresse a, int limite) {
        return lire(a.tenant(), chemin(a, "/traces?limite=" + limite), new ParameterizedTypeReference<>() {
        });
    }

    public Mono<List<ApplicationPublique>> applications(UUID tenant, UUID organisationKernel) {
        return lire(tenant, "/v1/platform/organizations/" + organisationKernel + "/applications",
                new ParameterizedTypeReference<>() {
                });
    }

    // ==================== Opérations ====================

    /** @param cle répéter l'appel avec la même clé rend le même résultat sans refaire l'acte */
    public Mono<Resultat> executer(Adresse a, String operation, UUID cle, Map<String, Object> parametres) {
        return proteger(requete(HttpMethod.POST, a.tenant(), chemin(a, "/operations/" + operation + ":execute"))
                .header("Idempotency-Key", cle.toString())
                .bodyValue(Map.of("parametres", parametres))
                .retrieve().bodyToMono(Resultat.class));
    }

    public Mono<Void> annulerReservation(Adresse a, UUID reservation) {
        return envoyer(a, HttpMethod.POST, "/bookings/" + reservation + ":cancel", null);
    }

    // ==================== Transport ====================

    private static String chemin(Adresse a, String suite) {
        return "/v1/platform/businesses/" + a.application() + suite;
    }

    private WebClient.RequestBodySpec requete(HttpMethod methode, UUID tenant, String uri) {
        return http.method(methode).uri(uri)
                .header("X-BC-Platform-Key", properties.platformKey())
                .header("X-BC-Tenant-Id", String.valueOf(tenant));
    }

    private <T> Mono<T> lire(UUID tenant, String uri, ParameterizedTypeReference<T> type) {
        return proteger(requete(HttpMethod.GET, tenant, uri).retrieve().bodyToMono(type));
    }

    private Mono<Void> envoyer(Adresse a, HttpMethod methode, String suite, Object corps) {
        WebClient.RequestBodySpec requete = requete(methode, a.tenant(), chemin(a, suite));
        return proteger((corps == null ? requete : requete.bodyValue(corps)).retrieve().toBodilessEntity()).then();
    }

    private <T> Mono<T> proteger(Mono<T> appel) {
        return Mono.defer(() -> properties.configured() ? appel
                        : Mono.error(new EngineUnavailable("Les commandes en ligne ne sont pas configurées sur ce serveur.")))
                .onErrorMap(e -> !(e instanceof EngineUnavailable), BusinessCoreClient::traduire);
    }

    private static Throwable traduire(Throwable erreur) {
        if (erreur instanceof WebClientResponseException reponse) {
            HttpStatus statut = HttpStatus.resolve(reponse.getStatusCode().value());
            Probleme probleme = lireProbleme(reponse);
            String regle = probleme.violatedRule();
            // Une règle posée par le commerçant arrive avec son identifiant, pas avec un code.
            String code = regle == null ? "ENGINE_REFUSED" : regle.matches("[A-Z_]+") ? regle : EngineRefusal.RULE;
            // Clé refusée ou trop d'appels : réglage du serveur, pas une réponse à la demande. Même demande déjà
            // en cours : l'issue n'est pas connue.
            boolean issueInconnue = statut == null || statut.is5xxServerError() || statut == HttpStatus.UNAUTHORIZED
                    || statut == HttpStatus.TOO_MANY_REQUESTS || "IDEMPOTENCE_EN_COURS".equals(code);
            if (!issueInconnue) {
                return new EngineRefusal(statut, code, probleme.detail() == null
                        ? "Le moteur Business Core a refusé la demande." : probleme.detail());
            }
            log.warn("Business Core a répondu {} : {}", reponse.getStatusCode(), probleme.detail());
        } else {
            log.warn("Business Core injoignable : {}", erreur.toString());
        }
        return new EngineUnavailable("Le service de commande ne répond pas pour le moment. Réessayez dans un instant.");
    }

    private static Probleme lireProbleme(WebClientResponseException reponse) {
        try {
            Probleme probleme = reponse.getResponseBodyAs(Probleme.class);
            return probleme == null ? new Probleme(null, null) : probleme;
        } catch (RuntimeException illisible) {
            return new Probleme(null, null);
        }
    }
}
