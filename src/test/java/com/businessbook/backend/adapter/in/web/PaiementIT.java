package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.infrastructure.kernel.KernelPaymentService.PaymentOrder;
import com.businessbook.backend.infrastructure.kernel.KernelPaymentService.Status;
import com.businessbook.backend.support.IntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import java.util.stream.StreamSupport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@DisplayName("Boost, publicités et distinctions")
class PaiementIT extends IntegrationTest {

    private Compte proprietaire;
    private UUID entreprise;
    private String mot;

    @BeforeEach
    void preparer() {
        proprietaire = compte();
        mot = "zp" + UUID.randomUUID().toString().substring(0, 8);
        entreprise = entreprise(proprietaire, "Entreprise " + mot);
    }

    /** Ce que le kernel répond désormais pour cet encaissement. */
    private void encaissement(UUID ordre, Status statut) {
        Mono<PaymentOrder> reponse = Mono.just(new PaymentOrder(ordre, BigDecimal.TEN, "XAF", "MYCOOLPAY",
                "MOBILE_MONEY", statut, null, "https://payer.exemple.cm"));
        when(paiements.initiate(any())).thenReturn(reponse);
        when(paiements.refreshOrder(ordre)).thenReturn(reponse);
    }

    private static Map<String, Object> boost(String formule) {
        return Map.of("plan", formule, "method", "MOBILE_MONEY", "payerReference", "699000000");
    }

    @Test
    @DisplayName("un Boost agit une fois payé, et renouveler avant la fin ajoute les jours")
    void boost() {
        String page = "/api/organizations/" + entreprise + "/boost";
        String misesEnAvant = "/api/organizations/search?featured=true&q=" + mot;
        UUID ordre = UUID.randomUUID();
        encaissement(ordre, Status.PENDING);
        post(proprietaire, page + "/checkout", boost("MONTHLY")).attendre(201);
        post(proprietaire, page + "/checkout", boost("MONTHLY")).attendre(201);
        JsonNode attente = get(proprietaire, page).attendre(200).corps();
        assertThat(attente.get("status").asText()).isEqualTo("PENDING");
        assertThat(attente.get("paymentOrderId").asText()).isEqualTo(ordre.toString());
        assertThat(get(null, misesEnAvant).attendre(200).corps().get("content")).isEmpty();

        encaissement(ordre, Status.SUCCESS);
        assertThat(post(proprietaire, page + "/confirm/" + ordre, null).attendre(200).corps().get("active").asBoolean()).isTrue();
        assertThat(get(null, misesEnAvant).attendre(200).corps().get("content")).hasSize(1);

        // Un renouvellement pas encore payé n'efface pas la période en cours.
        encaissement(UUID.randomUUID(), Status.PENDING);
        post(proprietaire, page + "/checkout", boost("YEARLY")).attendre(201);
        JsonNode renouvellement = get(proprietaire, page).attendre(200).corps();
        assertThat(renouvellement.get("status").asText()).isEqualTo("PENDING");
        assertThat(Instant.parse(renouvellement.get("activeUntil").asText())).isAfter(Instant.now());

        encaissement(UUID.randomUUID(), Status.SUCCESS);
        post(proprietaire, page + "/checkout", boost("QUARTERLY")).attendre(201);
        Instant fin = Instant.parse(get(proprietaire, page).attendre(200).corps().get("expiresAt").asText());
        assertThat(fin).isAfter(Instant.now().plus(119, ChronoUnit.DAYS));

        // Un paiement ne sert qu'une fois, même une fois sa période terminée.
        db.sql("UPDATE boost_subscription SET status = 'EXPIRED', expires_at = started_at WHERE organization_id = :id")
                .bind("id", entreprise).then().block();
        assertThat(post(proprietaire, page + "/confirm/" + ordre, null).attendre(200).corps().get("active").asBoolean()).isFalse();
    }

    private JsonNode affichee() {
        JsonNode publicites = get(null, "/api/ads/slot/HOME_HERO?limit=1000").attendre(200).corps();
        return StreamSupport.stream(publicites.spliterator(), false)
                .filter(p -> p.get("title").asText().contains(mot)).findFirst().orElse(null);
    }

    @Test
    @DisplayName("une publicité n'est affichée qu'une fois payée, et ses clics sont comptés")
    void publicite() {
        String page = "/api/organizations/" + entreprise + "/ads";
        UUID ordre = UUID.randomUUID();
        encaissement(ordre, Status.PENDING);
        post(proprietaire, page + "/checkout", Map.of("title", "Soldes " + mot, "imageUrl", "/uploads/a.png",
                "targetUrl", "https://exemple.cm", "placement", "HOME_HERO", "days", 7, "method", "MOBILE_MONEY",
                "payerReference", "699000000")).attendre(201);
        assertThat(affichee()).isNull();
        JsonNode campagne = get(proprietaire, page).attendre(200).corps().get(0);
        assertThat(campagne.get("paymentOrderId").asText()).isEqualTo(ordre.toString());

        encaissement(ordre, Status.SUCCESS);
        assertThat(post(proprietaire, page + "/confirm/" + ordre, null).attendre(200).corps().get("isActive").asBoolean()).isTrue();
        JsonNode vue = affichee();
        assertThat(vue).isNotNull();
        assertThat(vue.has("paymentOrderId")).isFalse();
        post(null, "/api/public/ads/" + campagne.get("id").asText() + "/click", null).attendre(200);
        JsonNode bilan = get(proprietaire, page).attendre(200).corps().get(0);
        assertThat(bilan.get("impressions").asInt()).isEqualTo(1);
        assertThat(bilan.get("clicks").asInt()).isEqualTo(1);

        // Un paiement ne sert qu'une fois : confirmer de nouveau ne relance pas une campagne arrêtée.
        put(proprietaire, page + "/" + campagne.get("id").asText(), Map.of("isActive", false)).attendre(200);
        JsonNode reconfirmee = post(proprietaire, page + "/confirm/" + ordre, null).attendre(200).corps();
        assertThat(reconfirmee.get("isActive").asBoolean()).isFalse();
        assertThat(reconfirmee.get("endDate").asText()).isEqualTo(bilan.get("endDate").asText());
    }

    @Test
    @DisplayName("une distinction ajoutée apparaît sur la fiche")
    void distinction() {
        String page = "/api/organizations/" + entreprise + "/awards";
        UUID id = post(proprietaire, page, Map.of("name", "Prix " + mot, "year", 2026)).attendre(201).id();
        assertThat(get(null, page).attendre(200).corps().get(0).get("name").asText()).isEqualTo("Prix " + mot);
        put(proprietaire, page + "/" + id, Map.of("name", "Prix modifié", "year", 2025)).attendre(200);
        delete(proprietaire, page + "/" + id).attendre(204);
        assertThat(get(null, page).attendre(200).corps()).isEmpty();
    }
}
