package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Avis, réponses, votes et modération")
class AvisIT extends IntegrationTest {

    private Compte proprietaire;
    private Compte cliente;
    private UUID entreprise;
    private UUID avis;

    @BeforeEach
    void preparer() {
        proprietaire = commercant();
        cliente = compte();
        entreprise = entreprise(proprietaire, "Avis " + UUID.randomUUID());
        avis = post(cliente, "/api/organizations/" + entreprise + "/reviews", Map.of(
                "rating", 4, "title", "Très bien", "content", "Accueil soigné")).attendre(201).id();
    }

    private double note() {
        return get(null, "/api/organizations/" + entreprise).attendre(200).corps().path("averageRating").asDouble(0);
    }

    private int nombre() {
        return get(null, "/api/organizations/" + entreprise).attendre(200).corps().get("reviewCount").asInt();
    }

    @Test
    @DisplayName("un avis change la note affichée et prévient l'entreprise ; un second avis est refusé")
    void deposer() {
        assertThat(note()).isEqualTo(4.0);
        assertThat(nombre()).isEqualTo(1);
        assertThat(get(proprietaire, "/api/notifications").attendre(200).corps().toString()).contains("review_received");
        assertThat(get(cliente, "/api/notifications").attendre(200).corps()).isEmpty();

        post(cliente, "/api/organizations/" + entreprise + "/reviews", Map.of("rating", 1, "content", "Encore")).attendre(409);
        post(compte(), "/api/organizations/" + entreprise + "/reviews", Map.of("rating", 2, "content", "Moyen")).attendre(201);
        assertThat(note()).isEqualTo(3.0);

        delete(cliente, "/api/reviews/" + avis).attendre(204);
        assertThat(note()).isEqualTo(2.0);
        assertThat(nombre()).isEqualTo(1);
    }

    @Test
    @DisplayName("seule l'entreprise répond ; la réponse apparaît sous l'avis et prévient son auteur")
    void repondre() {
        post(cliente, "/api/reviews/" + avis + "/respond", Map.of("content", "Moi-même")).attendre(403);
        post(proprietaire, "/api/reviews/" + avis + "/respond", Map.of("content", "Merci Awa")).attendre(201);

        var liste = get(null, "/api/organizations/" + entreprise + "/reviews").attendre(200).corps();
        var premier = liste.isArray() ? liste.get(0) : liste.get("content").get(0);
        assertThat(premier.get("responseContent").asText()).isEqualTo("Merci Awa");
        assertThat(get(cliente, "/api/notifications").attendre(200).corps().toString()).contains("review_response");
    }

    @Test
    @DisplayName("un vote se change mais ne se cumule pas")
    void voter() {
        Compte lecteur = compte();
        post(lecteur, "/api/reviews/" + avis + "/vote", Map.of("voteType", "helpful")).attendre(200);
        var apres = post(lecteur, "/api/reviews/" + avis + "/vote", Map.of("voteType", "not_helpful")).attendre(200).corps();
        assertThat(apres.get("helpfulCount").asInt()).isZero();
        assertThat(apres.get("unhelpfulCount").asInt()).isEqualTo(1);
    }

    @Test
    @DisplayName("un avis signalé puis retiré disparaît et ne compte plus dans la note")
    void moderer() {
        post(proprietaire, "/api/reviews/" + avis + "/report", Map.of("reason", "fake", "description", "Jamais venue")).attendre(201);
        Compte admin = administrateur();
        var signalements = get(admin, "/api/admin/reports?status=PENDING&size=100").attendre(200).corps().get("content");
        UUID signalement = null;
        for (var s : signalements) {
            if (s.get("targetId").asText().equals(avis.toString())) signalement = UUID.fromString(s.get("id").asText());
        }
        assertThat(signalement).isNotNull();

        var decision = post(admin, "/api/admin/reports/" + signalement + "/resolve",
                Map.of("action", "DELETE", "notes", "Avis inventé")).attendre(200).corps();
        assertThat(decision.get("status").asText()).isEqualTo("RESOLVED");
        assertThat(nombre()).isZero();
        assertThat(get(cliente, "/api/notifications").attendre(200).corps().toString()).contains("review_moderated");
        post(admin, "/api/admin/reports/" + signalement + "/resolve", Map.of("action", "DISMISS")).attendre(404);
    }
}
