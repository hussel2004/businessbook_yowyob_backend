package com.businessbook.backend.infrastructure.security;

import com.businessbook.backend.infrastructure.security.OrganizationAccessFilter.Cible;
import com.businessbook.backend.infrastructure.security.OrganizationAccessFilter.Regle;
import com.businessbook.backend.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpMethod;
import org.springframework.http.server.PathContainer;
import org.springframework.web.reactive.result.method.annotation.RequestMappingHandlerMapping;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Garde des objets d'entreprise")
class OrganizationAccessFilterIT extends IntegrationTest {

    /**
     * Écritures volontairement sans contrôle d'entreprise : elles portent sur l'utilisateur lui-même, ou
     * le contrôleur vérifie lui-même. Une nouvelle route d'écriture doit être couverte par la garde ou
     * ajoutée ici en connaissance de cause.
     */
    private static final Set<String> SANS_ENTREPRISE = Set.of(
            "POST /api/organizations",
            "POST /api/organizations/{}/reviews", "POST /api/organizations/{}/quick-rate",
            "POST /api/organizations/{}/inquiries", "POST /api/organizations/{}/suggestions",
            "POST /api/organizations/{}/orders", "POST /api/orders/{}/cancel", "POST /api/orders/{}/accept-quote",
            "POST /api/posts/{}/like", "DELETE /api/posts/{}/like", "POST /api/promotions/{}/redeem",
            "PUT /api/reviews/{}", "DELETE /api/reviews/{}", "POST /api/reviews/{}/vote", "DELETE /api/reviews/{}/vote",
            "POST /api/reviews/{}/report",
            "POST /api/media/reorder",
            "POST /api/uploads/{}", "POST /api/uploads/services", "POST /api/uploads/signature", "POST /api/uploads/kernel",
            "POST /api/analytics/view", "POST /api/analytics/click/{}", "POST /api/public/ads/{}/click");

    private static final List<String> PREFIXES_PERSONNELS = List.of(
            "/api/auth/", "/api/actors/me", "/api/favorites", "/api/notifications", "/api/invitations");

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping routes;

    private Compte proprietaire;
    private Compte inconnu;
    private UUID entreprise;

    @BeforeEach
    void preparer() {
        proprietaire = commercant();
        inconnu = compte();
        entreprise = entreprise(proprietaire, "Garde " + UUID.randomUUID());
    }

    @Test
    @DisplayName("aucune route d'écriture n'échappe à la garde sans être listée")
    void toutesLesEcrituresSontCouvertes() {
        Set<String> oubliees = new TreeSet<>();
        Set<String> sansIdentifiant = new TreeSet<>();
        routes.getHandlerMethods().keySet().forEach(route -> route.getMethodsCondition().getMethods().stream()
                .filter(m -> !m.name().equals("GET"))
                .forEach(methode -> route.getPatternsCondition().getPatterns().forEach(motif -> {
                    String chemin = motif.getPatternString();
                    PathContainer exemple = PathContainer.parsePath(chemin.replaceAll("\\{[^}]+}", UUID.randomUUID().toString()));
                    Regle regle = OrganizationAccessFilter.trouver(HttpMethod.valueOf(methode.name()), exemple);
                    String cle = methode + " " + chemin.replaceAll("\\{[^}]+}", "{}");
                    boolean couverte = regle != null && regle.cible() != Cible.LIBRE;
                    if (!couverte && !SANS_ENTREPRISE.contains(cle)
                            && PREFIXES_PERSONNELS.stream().noneMatch(chemin::startsWith)) {
                        oubliees.add(cle);
                    }
                    if (couverte && regle.cible() != Cible.ADMIN
                            && OrganizationAccessFilter.identifiant(regle, exemple) == null) {
                        sansIdentifiant.add(cle);
                    }
                })));
        assertThat(oubliees).isEmpty();
        assertThat(sansIdentifiant).as("écritures que la garde refuserait toujours").isEmpty();
    }

    @Test
    @DisplayName("un inconnu ne modifie ni l'entreprise, ni ses services, ni ses promotions")
    void ecrituresRefusees() {
        UUID service = post(proprietaire, "/api/organizations/" + entreprise + "/services",
                Map.of("name", "Coupe", "priceType", "fixed", "priceMin", 5000)).attendre(201).id();
        UUID promotion = post(proprietaire, "/api/organizations/" + entreprise + "/promotions", Map.of(
                "title", "Rentrée", "startDate", Instant.now(),
                "endDate", Instant.now().plus(5, ChronoUnit.DAYS))).attendre(201).id();

        put(inconnu, "/api/organizations/" + entreprise, Map.of("longName", "Volée")).attendre(403);
        put(inconnu, "/api/services/" + service, Map.of("name", "Coupe", "priceMin", 1)).attendre(403);
        // Spring ignore les espaces autour d'un identifiant : la garde doit voir la même chose que lui
        put(inconnu, "/api/services/ " + service, Map.of("name", "Coupe", "priceMin", 1)).attendre(403);
        put(inconnu, "/api/services/" + service + " ", Map.of("name", "Coupe", "priceMin", 1)).attendre(403);
        put(inconnu, "/api/services/pas-un-identifiant", Map.of("name", "Coupe")).attendre(404);
        get(inconnu, "/api/organizations/ " + entreprise + "/inquiries").attendre(403);
        delete(inconnu, "/api/services/" + service).attendre(403);
        delete(inconnu, "/api/promotions/" + promotion).attendre(403);
        post(inconnu, "/api/organizations/" + entreprise + "/services", Map.of("name", "Intrus")).attendre(403);
        delete(inconnu, "/api/organizations/" + entreprise).attendre(403);
        put(null, "/api/services/" + service, Map.of("name", "Coupe")).attendre(401);

        put(proprietaire, "/api/services/" + service, Map.of("name", "Coupe homme", "priceMin", 6000)).attendre(200);
        assertThat(get(null, "/api/services/" + service).attendre(200).corps().get("name").asText()).isEqualTo("Coupe homme");
    }

    @Test
    @DisplayName("un lien qui exécuterait du code est refusé")
    void liensDangereux() {
        String fiche = "/api/organizations/" + entreprise;
        put(proprietaire, fiche, Map.of("websiteUrl", "javascript:alert(1)")).attendre(400);
        put(proprietaire, fiche, Map.of("websiteUrl", " JavaScript:alert(1)")).attendre(400);
        put(proprietaire, fiche, Map.of("websiteUrl", "data:text/html,<script>1</script>")).attendre(400);
        assertThat(put(proprietaire, fiche, Map.of("websiteUrl", "www.exemple.cm:8080/x")).attendre(200)
                .corps().get("websiteUrl").asText()).isEqualTo("https://www.exemple.cm:8080/x");
        post(proprietaire, fiche + "/verification", Map.of("documentType", "business_license",
                "fileUrl", "javascript:alert(1)", "fileName", "x.pdf")).attendre(400);
    }

    @Test
    @DisplayName("les messages d'une entreprise ne sont lus que par elle et par leur auteur")
    void messagesPrives() {
        UUID message = post(inconnu, "/api/organizations/" + entreprise + "/inquiries", Map.of(
                "name", "Awa", "subject", "Horaires", "message", "Ouvrez-vous le dimanche ?")).attendre(201).id();
        Compte curieux = compte();

        get(curieux, "/api/organizations/" + entreprise + "/inquiries").attendre(403);
        get(curieux, "/api/inquiries/" + message).attendre(403);
        get(null, "/api/organizations/" + entreprise + "/inquiries").attendre(401);
        get(proprietaire, "/api/organizations/" + entreprise + "/inquiries").attendre(200);

        post(proprietaire, "/api/inquiries/" + message + "/reply", Map.of("replyMessage", "Oui, de 9 h à 13 h")).attendre(200);
        var envoyes = get(inconnu, "/api/inquiries/sent").attendre(200).corps();
        assertThat(envoyes).hasSize(1);
        assertThat(envoyes.get(0).get("replyMessage").asText()).startsWith("Oui");
        assertThat(envoyes.get(0).get("organizationName").asText()).startsWith("Garde");
        assertThat(get(curieux, "/api/inquiries/sent").attendre(200).corps()).isEmpty();
    }

    @Test
    @DisplayName("un membre invité n'agit qu'après avoir accepté, et seulement selon son rôle")
    void equipe() {
        Compte employe = compte();
        String adresse = "employe-" + employe.id() + "@exemple.cm";
        db.sql("UPDATE actor SET email = :adresse WHERE id = :id")
                .bind("adresse", adresse).bind("id", acteur(employe)).then().block();
        String equipe = "/api/organizations/" + entreprise + "/members";

        post(proprietaire, equipe + "/invite", Map.of("email", "absent@exemple.cm", "role", "STAFF")).attendre(404);
        post(proprietaire, equipe + "/invite", Map.of("email", adresse, "role", "PATRON")).attendre(400);
        UUID membre = post(proprietaire, equipe + "/invite", Map.of("email", adresse, "role", "STAFF")).attendre(201).id();
        post(proprietaire, equipe + "/invite", Map.of("email", adresse, "role", "STAFF")).attendre(409);
        get(employe, "/api/organizations/" + entreprise + "/inquiries").attendre(403);

        post(inconnu, "/api/invitations/" + membre + "/accept", null).attendre(404);
        assertThat(get(employe, "/api/invitations").attendre(200).corps()).hasSize(1);
        post(employe, "/api/invitations/" + membre + "/accept", null).attendre(204);
        get(employe, "/api/organizations/" + entreprise + "/inquiries").attendre(200);
        put(employe, "/api/organizations/" + entreprise, Map.of("longName", "Renommée")).attendre(403);
        var miennes = get(employe, "/api/organizations/my").attendre(200).corps();
        assertThat(miennes.get(0).get("viewerRole").asText()).isEqualTo("STAFF");

        put(proprietaire, equipe + "/" + membre, Map.of("role", "MANAGER")).attendre(200);
        put(employe, "/api/organizations/" + entreprise, Map.of("longName", "Garde renommée")).attendre(200);
        delete(employe, equipe + "/" + membre).attendre(403);
        delete(proprietaire, equipe + "/" + membre).attendre(204);
        put(employe, "/api/organizations/" + entreprise, Map.of("longName", "Encore")).attendre(403);
    }

    @Test
    @DisplayName("l'administration est fermée aux autres, et un compte suspendu lit sans pouvoir agir")
    void administrationEtSuspension() {
        for (String page : List.of("dashboard/stats", "users", "organizations", "reports", "verifications", "categories")) {
            get(inconnu, "/api/admin/" + page).attendre(403);
        }
        Compte admin = administrateur();
        UUID acteur = acteur(inconnu);
        post(admin, "/api/admin/users/" + acteur + "/suspend", Map.of("reason", " ")).attendre(400);
        assertThat(post(admin, "/api/admin/users/" + acteur + "/suspend", Map.of("reason", "Faux avis"))
                .attendre(200).corps().get("isSuspended").asBoolean()).isTrue();

        var refus = post(inconnu, "/api/organizations/" + entreprise + "/inquiries", Map.of("message", "Bonjour")).attendre(403);
        assertThat(refus.corps().get("message").asText()).contains("suspendu");
        get(inconnu, "/api/organizations/" + entreprise).attendre(200);
        var profil = get(inconnu, "/api/auth/me").attendre(200).corps();
        assertThat(profil.get("isSuspended").asBoolean()).isTrue();
        assertThat(profil.get("suspensionReason").asText()).isEqualTo("Faux avis");

        post(admin, "/api/admin/users/" + acteur + "/reactivate", null).attendre(200);
        post(inconnu, "/api/organizations/" + entreprise + "/inquiries", Map.of("message", "Bonjour")).attendre(201);
        post(admin, "/api/admin/users/" + acteur(admin) + "/suspend", Map.of("reason", "test")).attendre(409);
    }
}
