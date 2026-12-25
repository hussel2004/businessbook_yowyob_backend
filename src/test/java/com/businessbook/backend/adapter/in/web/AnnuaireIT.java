package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.support.IntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.StreamSupport;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Annuaire : recherche, visibilité, audience et vérification")
class AnnuaireIT extends IntegrationTest {

    private Compte proprietaire;
    private UUID entreprise;
    private String mot;

    @BeforeEach
    void preparer() {
        proprietaire = commercant();
        mot = "zx" + UUID.randomUUID().toString().substring(0, 8);
        entreprise = entreprise(proprietaire, "Pâtisserie " + mot);
        agence(proprietaire, entreprise, "Bafoussam", 5.4778, 10.4176);
    }

    private List<String> chercher(String parametres) {
        JsonNode page = get(null, "/api/organizations/search?" + parametres).attendre(200).corps();
        List<String> noms = StreamSupport.stream(page.get("content").spliterator(), false)
                .map(o -> o.get("longName").asText()).toList();
        assertThat(page.get("totalElements").asInt()).isGreaterThanOrEqualTo(noms.size());
        return noms;
    }

    @Test
    @DisplayName("la recherche ignore accents et ordre des mots, et connaît la ville et la distance")
    void rechercher() {
        String nom = "Pâtisserie " + mot;
        assertThat(chercher("q=" + mot + " patisserie")).containsExactly(nom);
        assertThat(chercher("q=" + mot + "&city=bafoussam")).containsExactly(nom);
        assertThat(chercher("q=" + mot + "&city=Douala")).isEmpty();
        assertThat(chercher("q=" + mot + "&lat=5.48&lon=10.42&radius=5")).containsExactly(nom);
        assertThat(chercher("q=" + mot + "&lat=4.05&lon=9.70&radius=5")).isEmpty();

        JsonNode agences = get(null, "/api/agencies/search?q=" + mot).attendre(200).corps();
        assertThat(agences).hasSize(1);
        assertThat(agences.get(0).get("city").asText()).isEqualTo("Bafoussam");
    }

    @Test
    @DisplayName("une entreprise suspendue disparaît partout sauf pour son équipe, puis revient")
    void suspendre() {
        Compte admin = administrateur();
        post(admin, "/api/admin/organizations/" + entreprise + "/suspend", Map.of("reason", "Contrôle")).attendre(200);

        assertThat(chercher("q=" + mot)).isEmpty();
        assertThat(get(null, "/api/agencies/search?q=" + mot).attendre(200).corps()).isEmpty();
        get(null, "/api/organizations/" + entreprise).attendre(404);
        get(proprietaire, "/api/organizations/" + entreprise).attendre(200);
        assertThat(get(proprietaire, "/api/notifications").attendre(200).corps().toString()).contains("organization_status", "Contrôle");

        post(admin, "/api/admin/organizations/" + entreprise + "/reactivate", null).attendre(200);
        assertThat(chercher("q=" + mot)).hasSize(1);
    }

    @Test
    @DisplayName("un visiteur ne voit que les promotions et articles publiés")
    void brouillons() {
        String base = "/api/organizations/" + entreprise;
        UUID promotion = post(proprietaire, base + "/promotions", Map.of("title", "Moins 20 %", "discountType", "percentage",
                "discountValue", 20, "startDate", Instant.now().minus(1, ChronoUnit.DAYS),
                "endDate", Instant.now().plus(3, ChronoUnit.DAYS))).attendre(201).id();
        UUID article = post(proprietaire, base + "/posts", Map.of("title", "Nouveauté", "content", "Texte")).attendre(201).id();

        assertThat(get(null, base + "/promotions").attendre(200).corps().get("content")).isEmpty();
        assertThat(get(null, base + "/posts").attendre(200).corps().get("content")).isEmpty();
        get(null, "/api/posts/" + article).attendre(404);
        assertThat(get(proprietaire, base + "/promotions").attendre(200).corps().get("content")).hasSize(1);

        post(proprietaire, "/api/promotions/" + promotion + "/activate", null).attendre(200);
        post(proprietaire, "/api/posts/" + article + "/publish", null).attendre(200);
        JsonNode visibles = get(null, base + "/promotions").attendre(200).corps().get("content");
        assertThat(visibles).hasSize(1);
        assertThat(visibles.get(0).get("organizationName").asText()).contains(mot);
        get(null, "/api/posts/" + article).attendre(200);
    }

    @Test
    @DisplayName("vues, clics, favoris et apparitions se retrouvent aussitôt dans l'audience de l'entreprise")
    void audience() {
        Map<String, Object> cible = Map.of("targetType", "organization", "targetId", entreprise, "sessionId", "visiteur-1");
        post(null, "/api/analytics/view", cible).attendre(201);
        post(null, "/api/analytics/view", cible).attendre(201);
        post(null, "/api/analytics/click/phone", cible).attendre(201);
        post(null, "/api/analytics/click/autre", cible).attendre(400);
        chercher("q=" + mot);
        post(compte(), "/api/favorites", Map.of("favoritableType", "organization", "favoritableId", entreprise)).attendre(201);

        JsonNode bilan = get(proprietaire, "/api/analytics/organizations/" + entreprise).attendre(200).corps();
        assertThat(bilan.get("totalViews").asInt()).isEqualTo(2);
        assertThat(bilan.get("uniqueVisitors").asInt()).isEqualTo(1);
        assertThat(bilan.get("phoneClicks").asInt()).isEqualTo(1);
        assertThat(bilan.get("totalSearchImpressions").asInt()).isEqualTo(1);
        assertThat(bilan.get("favorites").asInt()).isEqualTo(1);
        get(compte(), "/api/analytics/organizations/" + entreprise).attendre(403);
    }

    @Test
    @DisplayName("valider un document donne le badge et prévient l'entreprise")
    void verifier() {
        UUID document = post(proprietaire, "/api/organizations/" + entreprise + "/verification", Map.of(
                "documentType", "BUSINESS_LICENSE", "fileUrl", "/uploads/rccm.pdf")).attendre(201).id();
        Compte admin = administrateur();
        post(admin, "/api/admin/verifications/" + document + "/reject", Map.of("reason", "")).attendre(400);
        JsonNode valide = post(admin, "/api/admin/verifications/" + document + "/approve", Map.of("notes", "Conforme"))
                .attendre(200).corps();
        assertThat(valide.get("organizationName").asText()).contains(mot);

        assertThat(get(null, "/api/organizations/" + entreprise).attendre(200).corps().get("isVerified").asBoolean()).isTrue();
        assertThat(get(proprietaire, "/api/notifications").attendre(200).corps().toString()).contains("verification_approved");
    }

    @Test
    @DisplayName("les chiffres de l'administration viennent de la base")
    void tableauDeBord() {
        Compte admin = administrateur();
        int avant = get(admin, "/api/admin/dashboard/stats").attendre(200).corps().get("totalOrganizations").asInt();
        entreprise(proprietaire, "Une de plus " + mot);
        JsonNode stats = get(admin, "/api/admin/dashboard/stats").attendre(200).corps();
        assertThat(stats.get("totalOrganizations").asInt()).isEqualTo(avant + 1);

        JsonNode jours = get(admin, "/api/admin/dashboard/signups?days=7").attendre(200).corps();
        assertThat(jours).hasSize(7);
        assertThat(jours.get(6).get("value").asInt()).isPositive();
        assertThat(get(admin, "/api/admin/dashboard/cities").attendre(200).corps().toString()).contains("Bafoussam");
        JsonNode ligne = get(admin, "/api/admin/organizations?search=" + mot).attendre(200).corps();
        assertThat(ligne.get("totalElements").asInt()).isEqualTo(2);
    }

    @Test
    @DisplayName("une catégorie se crée avec son seul nom et ne se supprime pas tant qu'elle sert")
    void categories() {
        Compte admin = administrateur();
        JsonNode categorie = post(admin, "/api/admin/categories", Map.of("name", "Épicerie " + mot)).attendre(201).corps();
        assertThat(categorie.get("slug").asText()).isEqualTo("epicerie-" + mot);
        String id = categorie.get("id").asText();

        put(proprietaire, "/api/organizations/" + entreprise + "/category", Map.of("categoryId", id)).attendre(200);
        assertThat(get(null, "/api/categories/" + id).attendre(200).corps().get("organizationCount").asInt()).isEqualTo(1);
        delete(admin, "/api/admin/categories/" + id).attendre(409);

        UUID voisine = entreprise(proprietaire, "Voisine " + mot);
        put(proprietaire, "/api/organizations/" + voisine + "/category", Map.of("categoryId", id)).attendre(200);
        assertThat(get(null, "/api/organizations/" + entreprise + "/similar").attendre(200).corps().get(0).get("id").asText())
                .isEqualTo(voisine.toString());
        delete(proprietaire, "/api/organizations/" + voisine).attendre(204);

        post(admin, "/api/admin/organizations/" + entreprise + "/suspend", Map.of("reason", "x")).attendre(200);
        assertThat(get(null, "/api/categories/" + id).attendre(200).corps().get("organizationCount").asInt()).isZero();
    }
}
