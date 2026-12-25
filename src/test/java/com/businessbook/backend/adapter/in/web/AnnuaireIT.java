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
import static org.assertj.core.api.Assertions.within;

@DisplayName("Annuaire : recherche, visibilité, audience et vérification")
class AnnuaireIT extends IntegrationTest {

    private Compte proprietaire;
    private UUID entreprise;
    private String mot;

    @BeforeEach
    void preparer() {
        proprietaire = compte();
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
    @DisplayName("un visiteur inscrit son entreprise sans étape de plus ; sa photo de profil se change et se retire")
    void premiereEntreprise() {
        Compte visiteur = compte();
        assertThat(get(visiteur, "/api/auth/me").attendre(200).corps().get("accountType").asText()).isEqualTo("VISITOR");
        entreprise(visiteur, "Première Entreprise");
        assertThat(get(visiteur, "/api/auth/me").corps().get("accountType").asText()).isEqualTo("BUSINESS");

        put(visiteur, "/api/actors/me", Map.of("displayName", "Awa", "avatarUrl", "/api/uploads/kernel/1")).attendre(200);
        assertThat(get(visiteur, "/api/auth/me").corps().get("avatarUrl").asText()).isEqualTo("/api/uploads/kernel/1");
        put(visiteur, "/api/actors/me", Map.of("avatarUrl", "")).attendre(200);
        var profil = get(visiteur, "/api/auth/me").corps();
        assertThat(profil.get("avatarUrl").isNull()).isTrue();
        assertThat(profil.get("displayName").asText()).isEqualTo("Awa");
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

        Map<String, Object> lecture = Map.of("targetType", "post", "targetId", article, "sessionId", "lecteur-1");
        post(null, "/api/analytics/view", lecture).attendre(201);
        post(null, "/api/analytics/view", lecture).attendre(201);
        assertThat(get(null, "/api/posts/" + article).attendre(200).corps().get("viewsCount").asInt()).isEqualTo(1);
    }

    @Test
    @DisplayName("un article se corrige, se retire et revient sans paraître nouveau ; chaque lecteur retrouve son « J'aime »")
    void articles() {
        JsonNode cree = post(proprietaire, "/api/organizations/" + entreprise + "/posts", Map.of("title", "Arrivage " + mot,
                "content", "Texte", "excerpt", "Résumé", "coverImageUrl", "/api/uploads/kernel/1")).attendre(201).corps();
        String page = "/api/posts/" + cree.get("id").asText(), lisible = "/api/posts/slug/" + cree.get("slug").asText();
        JsonNode corrige = put(proprietaire, page, Map.of("title", "Arrivage du jour", "excerpt", "", "coverImageUrl", ""))
                .attendre(200).corps();
        assertThat(corrige.get("content").asText()).isEqualTo("Texte");
        assertThat(corrige.hasNonNull("excerpt") || corrige.hasNonNull("coverImageUrl")).isFalse();

        String publie = post(proprietaire, page + "/publish", null).attendre(200).corps().get("publishedAt").asText();
        post(proprietaire, page + "/archive", null).attendre(200);
        get(null, lisible).attendre(404);
        JsonNode revenu = post(proprietaire, page + "/publish", null).attendre(200).corps();
        assertThat(Instant.parse(revenu.get("publishedAt").asText())).isCloseTo(Instant.parse(publie), within(1, ChronoUnit.SECONDS));

        Compte lecteur = compte();
        post(lecteur, page + "/like", null).attendre(200);
        assertThat(get(lecteur, lisible).attendre(200).corps().get("hasLiked").asBoolean()).isTrue();
        assertThat(get(compte(), lisible).attendre(200).corps().get("hasLiked").asBoolean()).isFalse();
        assertThat(get(null, lisible).attendre(200).corps().get("likesCount").asInt()).isEqualTo(1);
    }

    @Test
    @DisplayName("une promotion est vérifiée, et seule l'entreprise compte ses utilisations")
    void promotions() {
        String base = "/api/organizations/" + entreprise + "/promotions";
        Instant debut = Instant.now().minus(1, ChronoUnit.DAYS), fin = Instant.now().plus(3, ChronoUnit.DAYS);
        post(proprietaire, base, Map.of("title", "À l'envers", "startDate", fin, "endDate", debut)).attendre(400);
        post(proprietaire, base, Map.of("title", "Trop", "startDate", debut, "endDate", fin,
                "discountType", "percentage", "discountValue", 120)).attendre(400);

        UUID promotion = post(proprietaire, base, Map.of("title", "Une seule fois", "startDate", debut, "endDate", fin,
                "discountType", "fixed_amount", "discountValue", 500, "promoCode", "UNIQUE", "maxUses", 1)).attendre(201).id();
        String page = "/api/promotions/" + promotion;
        get(null, page).attendre(404);
        post(proprietaire, page + "/redeem", null).attendre(409);
        post(proprietaire, page + "/activate", null).attendre(200);
        get(null, page).attendre(200);

        post(compte(), page + "/redeem", null).attendre(403);
        assertThat(post(proprietaire, page + "/redeem", null).attendre(200).corps().get("currentUses").asInt()).isEqualTo(1);
        post(proprietaire, page + "/redeem", null).attendre(409);
        assertThat(get(null, base).attendre(200).corps().get("content")).isEmpty();

        // Un texte vide efface, un type vide retire la réduction, zéro lève la limite.
        JsonNode corrigee = put(proprietaire, page, Map.of("promoCode", "", "discountType", "", "maxUses", 0))
                .attendre(200).corps();
        assertThat(corrigee.get("title").asText()).isEqualTo("Une seule fois");
        assertThat(corrigee.hasNonNull("promoCode") || corrigee.hasNonNull("discountValue") || corrigee.hasNonNull("maxUses")).isFalse();
        assertThat(get(null, base).attendre(200).corps().get("content")).hasSize(1);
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

    @Test
    @DisplayName("une catégorie réunit ses sous-catégories, que l'on déplace sans jamais dépasser deux niveaux")
    void sousCategories() {
        Compte admin = administrateur();
        String categories = "/api/admin/categories";
        JsonNode mere = post(admin, categories, Map.of("name", "Restauration " + mot)).attendre(201).corps();
        String idMere = mere.get("id").asText();
        String idFille = post(admin, categories, Map.of("name", "Pizzeria " + mot, "parentId", idMere)).attendre(201).id().toString();
        String idCachee = post(admin, categories, Map.of("name", "Grillades " + mot, "parentId", idMere, "isActive", false)).attendre(201).id().toString();
        put(proprietaire, "/api/organizations/" + entreprise + "/category", Map.of("categoryId", idFille)).attendre(200);

        assertThat(chercher("category=" + mere.get("slug").asText())).containsExactly("Pâtisserie " + mot);
        JsonNode publique = get(null, "/api/categories/" + idMere).attendre(200).corps();
        assertThat(publique.get("organizationCount").asInt()).isEqualTo(1);
        assertThat(publique.get("children")).hasSize(1);

        post(admin, categories, Map.of("name", "Trop bas " + mot, "parentId", idFille)).attendre(400);
        put(admin, categories + "/" + idMere, Map.of("parentId", idMere)).attendre(400);
        delete(admin, categories + "/" + idMere).attendre(409);

        put(admin, categories + "/" + idFille, Map.of("name", "Pizzas " + mot)).attendre(200);
        assertThat(chercher("category=" + idMere)).isEmpty();
        assertThat(chercher("category=" + idFille)).hasSize(1);
        put(admin, categories + "/" + idMere, Map.of("parentId", idFille)).attendre(409);
        delete(admin, categories + "/" + idCachee).attendre(204);
        delete(admin, categories + "/" + idMere).attendre(204);
    }
}
