package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.application.order.EngineReconciler;
import com.businessbook.backend.support.IntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Activité en ligne d'une entreprise")
class ActiviteIT extends IntegrationTest {

    @Autowired
    private EngineReconciler reprise;

    private Compte proprietaire;

    @BeforeEach
    void preparer() {
        proprietaire = compte();
    }

    @AfterEach
    void reparer() {
        moteur.reparer();
    }

    private static String page(UUID entreprise) {
        return "/api/organizations/" + entreprise + "/activity";
    }

    @Test
    @DisplayName("le propriétaire ouvre son activité, les visiteurs voient ce qu'ils peuvent demander")
    void ouverture() {
        UUID entreprise = entreprise(proprietaire, "Salon Awa");
        UUID coupe = service(proprietaire, entreprise, Map.of("name", "Coupe", "priceType", "fixed", "priceMin", 5000, "durationMinutes", 45));
        UUID huile = service(proprietaire, entreprise, Map.of("name", "Huile", "priceType", "fixed", "priceMin", 2500, "orderMode", "ORDER"));
        UUID conseil = service(proprietaire, entreprise, Map.of("name", "Conseil", "priceType", "free", "orderMode", "NONE"));
        Map<String, String> demande = Map.of("template", "BEAUTE");

        assertThat(get(null, page(entreprise)).attendre(200).corps().get("status").asText()).isEqualTo("NONE");
        assertThat(get(proprietaire, "/api/activity/templates").attendre(200).corps()).isNotEmpty();
        assertThat(post(proprietaire, page(entreprise) + "/activate", demande).attendre(409).corps().get("error").asText())
                .isEqualTo("KERNEL_ORG_MISSING");
        rattacherAuKernel(entreprise);
        post(compte(), page(entreprise) + "/activate", demande).attendre(403);
        post(proprietaire, page(entreprise) + "/activate", Map.of("template", "INCONNU")).attendre(400);

        JsonNode reglages = post(proprietaire, page(entreprise) + "/activate", demande).attendre(200).corps();
        assertThat(reglages.get("status").asText()).isEqualTo("ACTIVE");
        assertThat(reglages.get("catalogPending").asBoolean()).isFalse();
        assertThat(reglages.get("schedule")).hasSize(7);
        assertThat(reglages.get("schedule").get(0).get("start").asText()).isEqualTo("09:00");
        assertThat(application(entreprise).offres).containsOnlyKeys(coupe, huile, conseil);
        assertThat(application(entreprise).offres.get(conseil).get("formePrix").asText()).isEqualTo("GRATUIT");

        JsonNode vitrine = get(null, page(entreprise)).attendre(200).corps();
        assertThat(vitrine.get("status").asText()).isEqualTo("ACTIVE");
        assertThat(vitrine.get("openDays")).hasSize(7);
        assertThat(vitrine.get("openBooking").asBoolean()).isFalse();
        assertThat(vitrine.get("services").get(coupe.toString()).asText()).isEqualTo("BOOKING");
        assertThat(vitrine.get("services").get(huile.toString()).asText()).isEqualTo("ORDER");
        assertThat(vitrine.get("services").has(conseil.toString())).isFalse();
        get(null, page(entreprise) + "/manage").attendre(401);
        get(compte(), page(entreprise) + "/manage").attendre(403);
    }

    @Test
    @DisplayName("le catalogue suit les services, même après une panne du moteur")
    void catalogue() {
        UUID entreprise = activite(proprietaire, "Boutique Biya", "BOUTIQUE");
        UUID sac = service(proprietaire, entreprise, Map.of("name", "Sac", "priceType", "fixed", "priceMin", 8000));
        assertThat(application(entreprise).offres.get(sac).get("prix").asInt()).isEqualTo(8000);

        moteur.enPanne = true;
        put(proprietaire, "/api/services/" + sac, Map.of("priceMin", 9000)).attendre(200);
        JsonNode reglages = get(proprietaire, page(entreprise) + "/manage").attendre(200).corps();
        assertThat(reglages.get("engineAvailable").asBoolean()).isFalse();
        assertThat(reglages.get("catalogPending").asBoolean()).isTrue();
        assertThat(reglages.get("rules").isNull()).isTrue();
        assertThat(get(null, page(entreprise)).attendre(200).corps().get("status").asText()).isEqualTo("ACTIVE");
        assertThat(get(null, "/api/organizations/" + entreprise + "/applications").attendre(200).corps()).isEmpty();

        moteur.reparer();
        reprise.run().block();
        assertThat(application(entreprise).offres.get(sac).get("prix").asInt()).isEqualTo(9000);
        assertThat(get(proprietaire, page(entreprise) + "/manage").corps().get("catalogPending").asBoolean()).isFalse();

        delete(proprietaire, "/api/services/" + sac).attendre(204);
        assertThat(application(entreprise).offres).isEmpty();
    }

    @Test
    @DisplayName("un service mal saisi est refusé avant d'atteindre le catalogue")
    void saisies() {
        UUID entreprise = entreprise(proprietaire, "Atelier");
        String services = "/api/organizations/" + entreprise + "/services";
        post(proprietaire, services, Map.of("name", "  ")).attendre(400);
        post(proprietaire, services, Map.of("name", "Table", "priceMin", -5)).attendre(400);
        post(proprietaire, services, Map.of("name", "Table", "priceType", "range", "priceMin", 10, "priceMax", 5)).attendre(400);
        post(proprietaire, services, Map.of("name", "Table", "durationMinutes", 5000)).attendre(400);
        post(proprietaire, services, Map.of("name", "Table", "orderMode", "TROC")).attendre(400);

        UUID table = service(proprietaire, entreprise, Map.of("name", "Table", "priceType", "range", "priceMin", 10, "priceMax", 50,
                "durationMinutes", 60, "orderMode", "QUOTE"));
        JsonNode modifie = put(proprietaire, "/api/services/" + table, Map.of("priceType", "fixed", "priceMin", 40,
                "durationMinutes", 0, "orderMode", "AUTO")).attendre(200).corps();
        assertThat(modifie.get("priceMax").isNull()).isTrue();
        assertThat(modifie.get("durationMinutes").isNull()).isTrue();
        assertThat(modifie.get("orderMode").isNull()).isTrue();
    }

    @Test
    @DisplayName("horaires, règles et pause sont transmis au moteur, dont les refus sont affichés")
    void reglages() {
        UUID entreprise = activite(proprietaire, "Restaurant Le Wouri", "RESTAURANT");
        String activite = page(entreprise);
        assertThat(get(null, activite).corps().get("openBooking").asBoolean()).isTrue();

        JsonNode horaires = put(proprietaire, activite + "/schedule", Map.of("ranges", List.of(
                Map.of("day", 5, "start", "18:00", "end", "23:00", "stepMinutes", 30, "places", 12)))).attendre(200).corps();
        assertThat(horaires.get("schedule")).hasSize(1);
        assertThat(get(null, activite).corps().get("openDays").toString()).isEqualTo("[5]");
        assertThat(put(proprietaire, activite + "/settings", Map.of("openBooking", false)).attendre(200)
                .corps().get("openBooking").asBoolean()).isFalse();

        var refus = post(proprietaire, activite + "/rules", Map.of("type", "MONTANT_MINIMUM", "kind", "ORDER", "threshold", 0)).attendre(400);
        assertThat(refus.corps().get("message").asText()).contains("seuil");
        UUID regle = post(proprietaire, activite + "/rules",
                Map.of("type", "MONTANT_MINIMUM", "kind", "ORDER", "threshold", 2000)).attendre(201).id();
        assertThat(get(proprietaire, activite + "/manage").corps().get("rules").get(0).get("kind").asText()).isEqualTo("ORDER");
        delete(proprietaire, activite + "/rules/" + regle).attendre(204);
        assertThat(get(proprietaire, activite + "/manage").corps().get("rules")).isEmpty();

        assertThat(put(proprietaire, activite + "/status", Map.of("paused", true)).attendre(200).corps().get("status").asText()).isEqualTo("PAUSED");
        assertThat(get(null, activite).corps().get("status").asText()).isEqualTo("PAUSED");
        put(proprietaire, activite + "/status", Map.of("paused", false)).attendre(200);
        assertThat(get(null, activite).corps().get("status").asText()).isEqualTo("ACTIVE");
    }

    @Test
    @DisplayName("un gérant règle l'activité, seul le propriétaire l'ouvre ou la ferme")
    void droits() {
        UUID entreprise = activite(proprietaire, "Équipe", "BOUTIQUE");
        Compte gerant = compte();
        Compte employe = compte();
        embaucher(proprietaire, entreprise, gerant, "MANAGER");
        embaucher(proprietaire, entreprise, employe, "STAFF");

        put(gerant, page(entreprise) + "/status", Map.of("paused", false)).attendre(200);
        delete(gerant, page(entreprise)).attendre(403);
        get(employe, page(entreprise) + "/manage").attendre(403);
        put(employe, page(entreprise) + "/status", Map.of("paused", true)).attendre(403);
        get(employe, "/api/organizations/" + entreprise + "/orders").attendre(200);

        delete(proprietaire, page(entreprise)).attendre(204);
        assertThat(get(null, page(entreprise)).corps().get("status").asText()).isEqualTo("NONE");
        put(proprietaire, page(entreprise) + "/status", Map.of("paused", true)).attendre(409);
        post(proprietaire, page(entreprise) + "/activate", Map.of("template", "RESTAURANT")).attendre(200);
        assertThat(get(null, page(entreprise)).corps().get("template").asText()).isEqualTo("RESTAURANT");
    }

    @Test
    @DisplayName("la recherche et la carte peuvent se limiter aux entreprises ouvertes en ligne")
    void recherche() {
        String mot = "zy" + UUID.randomUUID().toString().substring(0, 8);
        UUID ouverte = activite(proprietaire, "Ouverte " + mot, "BOUTIQUE");
        UUID fermee = entreprise(proprietaire, "Fermée " + mot);
        agence(proprietaire, ouverte, "Yaoundé", 3.86, 11.52);
        agence(proprietaire, fermee, "Yaoundé", 3.87, 11.53);
        String liste = "/api/organizations/search?q=" + mot;
        String carte = "/api/agencies/search?city=yaounde&q=" + mot;

        assertThat(get(null, liste).attendre(200).corps().get("totalElements").asInt()).isEqualTo(2);
        assertThat(get(null, carte).attendre(200).corps()).hasSize(2);
        JsonNode enLigne = get(null, liste + "&online=true").attendre(200).corps().get("content");
        assertThat(enLigne).hasSize(1);
        assertThat(enLigne.get(0).get("id").asText()).isEqualTo(ouverte.toString());
        assertThat(enLigne.get(0).get("acceptsOrders").asBoolean()).isTrue();
        assertThat(get(null, carte + "&online=true").attendre(200).corps()).hasSize(1);

        put(proprietaire, page(ouverte) + "/status", Map.of("paused", true)).attendre(200);
        assertThat(get(null, liste + "&online=true").attendre(200).corps().get("content")).isEmpty();
    }

    @Test
    @DisplayName("les applications de l'entreprise s'affichent dès que son espace kernel est connu")
    void applications() {
        UUID entreprise = entreprise(proprietaire, "Développeuse");
        String url = "/api/organizations/" + entreprise + "/applications";
        assertThat(get(null, url).attendre(200).corps()).isEmpty();
        rattacherAuKernel(entreprise);
        get(proprietaire, "/api/auth/me").attendre(200);
        assertThat(get(null, url).attendre(200).corps().get(0).get("url").asText()).isEqualTo("https://caisse.exemple.cm");
        assertThat(get(null, "/api/organizations/" + UUID.randomUUID() + "/applications").attendre(200).corps()).isEmpty();
    }
}
