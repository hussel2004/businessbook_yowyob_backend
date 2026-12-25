package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.application.order.EngineReconciler;
import com.businessbook.backend.support.IntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.StreamSupport;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Commandes, réservations et devis")
class CommandeIT extends IntegrationTest {

    private static final LocalDate DEMAIN = LocalDate.now(ZoneId.of("Africa/Douala")).plusDays(1);

    @Autowired
    private EngineReconciler reprise;

    private Compte proprietaire;
    private Compte cliente;

    @BeforeEach
    void preparer() {
        proprietaire = commercant();
        cliente = compte();
    }

    @AfterEach
    void reparer() {
        moteur.reparer();
    }

    private static String commandes(UUID entreprise) {
        return "/api/organizations/" + entreprise + "/orders";
    }

    private static Map<String, Object> demande(String sorte, UUID service, Map<String, Object> champs) {
        Map<String, Object> d = new HashMap<>(Map.of("id", UUID.randomUUID(), "kind", sorte,
                "customerName", "Awa Ndiaye", "customerPhone", "+237 6 99 00 11 22"));
        if (service != null) {
            d.put("serviceId", service);
        }
        d.putAll(champs);
        return d;
    }

    private static String creneau(int heure) {
        return DEMAIN + "T%02d:00:00+01:00".formatted(heure);
    }

    private static String statut(Reponse r) {
        return r.corps().get("status").asText();
    }

    private static List<String> actions(Reponse r) {
        return StreamSupport.stream(r.corps().get("actions").spliterator(), false).map(JsonNode::asText).toList();
    }

    private List<String> notifications(Compte compte) {
        return StreamSupport.stream(get(compte, "/api/notifications").attendre(200).corps().spliterator(), false)
                .map(n -> n.get("title").asText()).toList();
    }

    /** La reprise ne touche pas aux demandes de moins de 30 secondes, peut-être encore en cours d'envoi. */
    private void reprendre() {
        db.sql("UPDATE customer_order SET created_at = created_at - INTERVAL '1 minute' WHERE status = 'PROCESSING'").then().block();
        reprise.run().block();
    }

    @SafeVarargs
    private static List<Reponse> ensemble(Supplier<Reponse>... appels) {
        return Arrays.stream(appels).map(CompletableFuture::supplyAsync).toList().stream()
                .map(CompletableFuture::join).toList();
    }

    @Test
    @DisplayName("une commande va du client à l'entreprise, jusqu'à l'avis « client vérifié »")
    void commandeComplete() {
        UUID entreprise = activite(proprietaire, "Boulangerie Akwa", "BOUTIQUE");
        UUID pain = service(proprietaire, entreprise, Map.of("name", "Pain", "priceType", "fixed", "priceMin", 500));
        Compte employe = compte();
        embaucher(proprietaire, entreprise, employe, "STAFF");

        var envoi = demande("ORDER", pain, Map.of("quantity", 3, "expectedPrice", 500, "note", "Bien cuit"));
        Reponse passee = post(cliente, commandes(entreprise), envoi).attendre(201);
        assertThat(statut(passee)).isEqualTo("PENDING");
        assertThat(passee.corps().get("amount").decimalValue()).isEqualByComparingTo("1500");
        assertThat(passee.corps().get("reference").asText()).hasSize(6);
        assertThat(actions(passee)).containsExactly("CANCEL");
        assertThat(post(cliente, commandes(entreprise), envoi).attendre(201).id()).isEqualTo(passee.id());
        assertThat(application(entreprise).resultats).hasSize(1);
        post(compte(), commandes(entreprise), envoi).attendre(409);

        assertThat(notifications(proprietaire)).contains("Nouvelle commande de Awa Ndiaye");
        assertThat(notifications(employe)).contains("Nouvelle commande de Awa Ndiaye");
        String commande = "/api/orders/" + passee.id();
        get(compte(), commande).attendre(404);
        get(null, commande).attendre(401);
        get(compte(), commandes(entreprise)).attendre(403);
        put(compte(), commande + "/status", Map.of("status", "ACCEPTED")).attendre(403);
        put(cliente, commande + "/status", Map.of("status", "ACCEPTED")).attendre(403);

        assertThat(get(employe, commandes(entreprise) + "?status=PENDING,ACCEPTED&kind=ORDER").attendre(200)
                .corps().get("content")).hasSize(1);
        assertThat(get(employe, commandes(entreprise) + "?status=COMPLETED").corps().get("totalElements").asInt()).isZero();
        assertThat(actions(get(employe, commande).attendre(200))).containsExactlyInAnyOrder("ACCEPT", "REJECT");
        put(employe, commande + "/status", Map.of("status", "COMPLETED")).attendre(409);
        put(employe, commande + "/status", Map.of("status", "REJECTED")).attendre(400);
        put(employe, commande + "/status", Map.of("status", "PENDING")).attendre(400);
        assertThat(statut(put(employe, commande + "/status", Map.of("status", "ACCEPTED", "message", "Prête à 15 h")).attendre(200)))
                .isEqualTo("ACCEPTED");
        assertThat(notifications(cliente)).contains("Votre commande est acceptée");
        post(cliente, commande + "/cancel", null).attendre(409);

        String avis = "/api/organizations/" + entreprise + "/reviews";
        UUID premier = post(cliente, avis, Map.of("rating", 5, "content", "Très bon pain")).attendre(201).id();
        assertThat(get(cliente, "/api/reviews/" + premier).attendre(200).corps().get("isVerifiedPurchase").asBoolean()).isFalse();
        put(proprietaire, commande + "/status", Map.of("status", "COMPLETED")).attendre(200);
        assertThat(get(cliente, "/api/reviews/" + premier).attendre(200).corps().get("isVerifiedPurchase").asBoolean()).isTrue();

        JsonNode bilan = get(proprietaire, commandes(entreprise) + "/summary").attendre(200).corps();
        assertThat(bilan.get("toHandle").asInt()).isZero();
        assertThat(bilan.get("completedMonth").asInt()).isEqualTo(1);
        assertThat(bilan.get("amountMonth").decimalValue()).isEqualByComparingTo("1500");
        assertThat(get(proprietaire, commande).corps().get("sentToKernel").asBoolean()).isFalse();
        assertThat(get(cliente, "/api/orders/mine").attendre(200).corps().get("content")).hasSize(1);
        assertThat(get(proprietaire, "/api/organizations/" + entreprise + "/activity/manage/traces").attendre(200)
                .corps().get(0).get("kind").asText()).isEqualTo("ORDER");
    }

    @Test
    @DisplayName("le client ne paie jamais un autre prix que celui qu'il a vu")
    void prix() {
        UUID entreprise = activite(proprietaire, "Prix", "BOUTIQUE");
        UUID pain = service(proprietaire, entreprise, Map.of("name", "Pain", "priceType", "fixed", "priceMin", 500));

        var perime = post(cliente, commandes(entreprise), demande("ORDER", pain, Map.of("expectedPrice", 400))).attendre(409);
        assertThat(perime.corps().get("error").asText()).isEqualTo("PRIX_MODIFIE");
        assertThat(perime.corps().get("message").asText()).contains("500 FCFA");
        assertThat(get(cliente, "/api/orders/mine").corps().get("content")).isEmpty();

        // Le moteur a gardé un ancien prix : le catalogue est renvoyé, le client n'en sait rien
        db.sql("UPDATE service SET price_min = 650 WHERE id = :id").bind("id", pain).then().block();
        var passee = post(cliente, commandes(entreprise), demande("ORDER", pain, Map.of("expectedPrice", 650))).attendre(201);
        assertThat(passee.corps().get("unitPrice").decimalValue()).isEqualByComparingTo("650");

        // Il a même perdu l'article
        application(entreprise).offres.clear();
        post(cliente, commandes(entreprise), demande("ORDER", pain, Map.of())).attendre(201);
    }

    @Test
    @DisplayName("les règles du commerçant s'appliquent, un refus ne laisse aucune trace")
    void regles() {
        UUID entreprise = activite(proprietaire, "Règles", "BOUTIQUE");
        UUID pain = service(proprietaire, entreprise, Map.of("name", "Pain", "priceType", "fixed", "priceMin", 500));
        String regles = "/api/organizations/" + entreprise + "/activity/rules";
        post(proprietaire, regles, Map.of("type", "MONTANT_MINIMUM", "kind", "ORDER", "threshold", 1000)).attendre(201);
        post(proprietaire, regles, Map.of("type", "REMISE_QUANTITE", "kind", "ORDER", "threshold", 10, "discount", 10)).attendre(201);

        var refus = post(cliente, commandes(entreprise), demande("ORDER", pain, Map.of())).attendre(422);
        assertThat(refus.corps().get("message").asText()).contains("minimum");
        assertThat(refus.corps().get("error").asText()).isEqualTo("RULE_REFUSED");
        assertThat(get(cliente, "/api/orders/mine").corps().get("content")).isEmpty();

        JsonNode grosse = post(cliente, commandes(entreprise), demande("ORDER", pain, Map.of("quantity", 10))).attendre(201).corps();
        assertThat(grosse.get("amountBeforeDiscount").decimalValue()).isEqualByComparingTo("5000");
        assertThat(grosse.get("amount").decimalValue()).isEqualByComparingTo("4500");
        assertThat(grosse.get("notes")).as("les remarques des règles sont pour l'entreprise").isEmpty();
        assertThat(get(proprietaire, "/api/orders/" + grosse.get("id").asText()).corps().get("notes")).hasSize(1);
    }

    @Test
    @DisplayName("les saisies impossibles sont refusées avant d'atteindre le moteur")
    void saisies() {
        UUID entreprise = activite(proprietaire, "Saisies", "AUTRE");
        UUID pain = service(proprietaire, entreprise, Map.of("name", "Pain", "priceType", "fixed", "priceMin", 500));
        UUID coupe = service(proprietaire, entreprise, Map.of("name", "Coupe", "priceType", "fixed", "priceMin", 500, "orderMode", "BOOKING"));
        UUID ailleurs = service(proprietaire, entreprise(proprietaire, "Ailleurs"), Map.of("name", "Autre", "priceMin", 10));
        String url = commandes(entreprise);

        var telephone = post(cliente, url, demande("ORDER", pain, Map.of("customerPhone", "12"))).attendre(400);
        assertThat(telephone.corps().get("fieldErrors").get(0).get("field").asText()).isEqualTo("customerPhone");
        post(cliente, url, demande("ORDER", pain, Map.of("quantity", 0))).attendre(400);
        post(cliente, url, demande("ORDER", ailleurs, Map.of())).attendre(404);
        post(cliente, url, demande("ORDER", null, Map.of())).attendre(400);
        post(cliente, url, demande("ORDER", pain, Map.of("agencyId", UUID.randomUUID()))).attendre(400);
        post(cliente, url, demande("BOOKING", coupe, Map.of())).attendre(400);
        assertThat(post(cliente, url, demande("ORDER", coupe, Map.of())).attendre(409).corps().get("error").asText())
                .isEqualTo("OFFER_CHANGED");
        post(null, url, demande("ORDER", pain, Map.of())).attendre(401);
        post(proprietaire, url, demande("ORDER", pain, Map.of())).attendre(403);
        assertThat(application(entreprise).resultats).isEmpty();

        for (int i = 0; i < 10; i++) {
            post(cliente, url, demande("ORDER", pain, Map.of())).attendre(201);
        }
        assertThat(post(cliente, url, demande("ORDER", pain, Map.of())).attendre(409).corps().get("error").asText())
                .isEqualTo("TOO_MANY_WAITING");
        put(proprietaire, "/api/organizations/" + entreprise + "/activity/status", Map.of("paused", true)).attendre(200);
        assertThat(post(compte(), url, demande("ORDER", pain, Map.of())).attendre(409).corps().get("error").asText())
                .isEqualTo("ACTIVITY_CLOSED");
    }

    @Test
    @DisplayName("un moteur muet ne perd aucune demande et n'en double aucune")
    void moteurMuet() {
        UUID entreprise = activite(proprietaire, "Coupure", "BOUTIQUE");
        UUID pain = service(proprietaire, entreprise, Map.of("name", "Pain", "priceType", "fixed", "priceMin", 500));

        moteur.enPanne = true;
        Reponse enAttente = post(cliente, commandes(entreprise), demande("ORDER", pain, Map.of("quantity", 2))).attendre(201);
        assertThat(statut(enAttente)).isEqualTo("PROCESSING");
        assertThat(get(proprietaire, commandes(entreprise)).corps().get("content")).isEmpty();
        reprendre();
        assertThat(statut(get(cliente, "/api/orders/" + enAttente.id()))).isEqualTo("PROCESSING");

        moteur.enPanne = false;
        reprendre();
        assertThat(statut(get(cliente, "/api/orders/" + enAttente.id()))).isEqualTo("PENDING");
        assertThat(notifications(cliente)).contains("Votre commande est transmise");
        assertThat(notifications(proprietaire)).contains("Nouvelle commande de Awa Ndiaye");

        // Exécutée, mais la réponse se perd
        moteur.perdreReponse = true;
        Reponse perdue = post(cliente, commandes(entreprise), demande("ORDER", pain, Map.of("quantity", 4))).attendre(201);
        assertThat(statut(perdue)).isEqualTo("PROCESSING");
        reprendre();
        reprendre();
        assertThat(get(cliente, "/api/orders/" + perdue.id()).corps().get("amount").decimalValue()).isEqualByComparingTo("2000");
        assertThat(application(entreprise).resultats).hasSize(2);
        assertThat(notifications(proprietaire).stream().filter(n -> n.startsWith("Nouvelle commande"))).hasSize(2);

        // Le moteur revient, mais refuse
        moteur.enPanne = true;
        Reponse refusee = post(cliente, commandes(entreprise), demande("ORDER", pain, Map.of())).attendre(201);
        moteur.enPanne = false;
        post(proprietaire, "/api/organizations/" + entreprise + "/activity/rules",
                Map.of("type", "MONTANT_MINIMUM", "kind", "ORDER", "threshold", 1000)).attendre(201);
        reprendre();
        JsonNode echec = get(cliente, "/api/orders/" + refusee.id()).corps();
        assertThat(echec.get("status").asText()).isEqualTo("FAILED");
        assertThat(echec.get("notes").get(0).asText()).contains("minimum");
        assertThat(notifications(cliente)).contains("Votre commande n'a pas abouti");
    }

    @Test
    @DisplayName("une réservation prend un créneau, le rend si elle est annulée, et n'est jamais vendue deux fois")
    void reservations() {
        UUID entreprise = activite(proprietaire, "Salon", "BEAUTE");
        UUID coupe = service(proprietaire, entreprise, Map.of("name", "Coupe", "priceType", "fixed", "priceMin", 5000, "durationMinutes", 60));
        String creneaux = "/api/organizations/" + entreprise + "/slots?date=" + DEMAIN + "&serviceId=" + coupe;
        assertThat(get(null, creneaux).attendre(200).corps()).hasSize(3);

        Compte autre = compte();
        List<Reponse> course = ensemble(
                () -> post(cliente, commandes(entreprise), demande("BOOKING", coupe, Map.of("slot", creneau(9)))),
                () -> post(autre, commandes(entreprise), demande("BOOKING", coupe, Map.of("slot", creneau(9)))));
        assertThat(course).extracting(Reponse::statut).containsExactlyInAnyOrder(201, 409);
        Reponse prise = course.stream().filter(r -> r.statut() == 201).findFirst().orElseThrow();
        Compte gagnante = course.get(0).statut() == 201 ? cliente : autre;
        assertThat(prise.corps().get("slotStart").asText()).startsWith(DEMAIN + "T09:00").endsWith("+01:00");
        assertThat(get(null, creneaux).corps().get(0).get("freePlaces").asInt()).isZero();

        String reservation = "/api/orders/" + prise.id();
        put(proprietaire, reservation + "/status", Map.of("status", "ACCEPTED")).attendre(200);
        assertThat(notifications(gagnante)).contains("Votre réservation est confirmée");
        put(proprietaire, reservation + "/status", Map.of("status", "COMPLETED")).attendre(409);
        assertThat(get(proprietaire, commandes(entreprise) + "?kind=BOOKING&sort=slot").corps().get("content")).hasSize(1);

        // Annulée pendant une panne : le créneau est rendu dès que le moteur revient
        moteur.enPanne = true;
        assertThat(statut(post(gagnante, reservation + "/cancel", null).attendre(200))).isEqualTo("CANCELLED");
        moteur.enPanne = false;
        assertThat(application(entreprise).reservations).hasSize(1);
        reprise.run().block();
        assertThat(application(entreprise).reservations).isEmpty();
        assertThat(notifications(proprietaire)).contains("Awa Ndiaye a annulé sa réservation");

        // Annulée avant même que le moteur ait confirmé
        moteur.perdreReponse = true;
        Reponse fantome = post(gagnante, commandes(entreprise), demande("BOOKING", coupe, Map.of("slot", creneau(10)))).attendre(201);
        assertThat(statut(fantome)).isEqualTo("PROCESSING");
        assertThat(application(entreprise).reservations).hasSize(1);
        post(gagnante, "/api/orders/" + fantome.id() + "/cancel", null).attendre(200);
        reprendre();
        assertThat(application(entreprise).reservations).isEmpty();
        assertThat(statut(get(gagnante, "/api/orders/" + fantome.id()))).isEqualTo("CANCELLED");

        // Refusée par l'entreprise : rendue aussitôt
        Reponse refusee = post(gagnante, commandes(entreprise), demande("BOOKING", coupe, Map.of("slot", creneau(11)))).attendre(201);
        put(proprietaire, "/api/orders/" + refusee.id() + "/status", Map.of("status", "REJECTED", "message", "Coiffeuse absente")).attendre(200);
        assertThat(application(entreprise).reservations).isEmpty();
        assertThat(get(gagnante, "/api/orders/" + refusee.id()).corps().get("businessMessage").asText()).isEqualTo("Coiffeuse absente");
    }

    @Test
    @DisplayName("une réservation laissée sans réponse est close à l'heure du rendez-vous")
    void sansReponse() {
        UUID entreprise = activite(proprietaire, "Table d'hôte", "RESTAURANT");
        Reponse table = post(cliente, commandes(entreprise), demande("BOOKING", null,
                Map.of("slot", creneau(11), "quantity", 1))).attendre(201);
        assertThat(table.corps().get("amount").isNull()).isTrue();
        assertThat(table.corps().get("serviceName").isNull()).isTrue();

        db.sql("UPDATE customer_order SET slot_start = NOW() - INTERVAL '1 minute' WHERE id = :id").bind("id", table.id()).then().block();
        assertThat(actions(get(proprietaire, "/api/orders/" + table.id()))).containsExactly("REJECT");
        reprise.run().block();
        JsonNode close = get(cliente, "/api/orders/" + table.id()).corps();
        assertThat(close.get("status").asText()).isEqualTo("CANCELLED");
        assertThat(close.get("cancelledBy").asText()).isEqualTo("SYSTEM");
        assertThat(notifications(cliente)).contains("Votre réservation n'a pas reçu de réponse");
    }

    @Test
    @DisplayName("un devis se négocie, et n'est accepté qu'au montant que le client a lu")
    void devis() {
        UUID entreprise = activite(proprietaire, "Menuiserie", "BOUTIQUE");
        UUID armoire = service(proprietaire, entreprise, Map.of("name", "Armoire", "priceType", "from", "priceMin", 50000));
        post(cliente, commandes(entreprise), demande("QUOTE", null, Map.of())).attendre(400);
        post(cliente, commandes(entreprise), demande("QUOTE", null, Map.of("note", "Un escalier"))).attendre(201);
        Reponse passee = post(cliente, commandes(entreprise), demande("QUOTE", armoire, Map.of("note", "2 portes"))).attendre(201);
        String devis = "/api/orders/" + passee.id();
        assertThat(passee.corps().get("amount").isNull()).isTrue();

        post(cliente, devis + "/accept-quote", Map.of("amount", 1)).attendre(409);
        put(proprietaire, devis + "/status", Map.of("status", "ACCEPTED")).attendre(409);
        put(cliente, devis + "/quote", Map.of("amount", 1)).attendre(403);
        put(proprietaire, devis + "/quote", Map.of("amount", 0)).attendre(400);
        put(proprietaire, devis + "/quote", Map.of("amount", 80000, "message", "Livrée en 2 semaines")).attendre(200);
        assertThat(notifications(cliente)).contains("Votre devis est prêt");
        put(proprietaire, devis + "/quote", Map.of("amount", 90000)).attendre(200);

        assertThat(post(cliente, devis + "/accept-quote", Map.of("amount", 80000)).attendre(409).corps().get("error").asText())
                .isEqualTo("QUOTE_CHANGED");
        post(compte(), devis + "/accept-quote", Map.of("amount", 90000)).attendre(404);
        assertThat(statut(post(cliente, devis + "/accept-quote", Map.of("amount", 90000)).attendre(200))).isEqualTo("ACCEPTED");
        assertThat(notifications(proprietaire)).contains("Awa Ndiaye a accepté votre devis");
        put(proprietaire, devis + "/quote", Map.of("amount", 1)).attendre(409);
        put(proprietaire, devis + "/status", Map.of("status", "COMPLETED")).attendre(200);
    }

    @Test
    @DisplayName("double clic et réponses simultanées ne comptent qu'une fois")
    void simultane() {
        UUID entreprise = activite(proprietaire, "Vitesse", "BOUTIQUE");
        UUID pain = service(proprietaire, entreprise, Map.of("name", "Pain", "priceType", "fixed", "priceMin", 500));
        var envoi = demande("ORDER", pain, Map.of());
        List<CompletableFuture<Reponse>> clics = IntStream.range(0, 6)
                .mapToObj(i -> CompletableFuture.supplyAsync(() -> post(cliente, commandes(entreprise), envoi))).toList();
        List<Reponse> reponses = new ArrayList<>(clics.stream().map(CompletableFuture::join).toList());
        assertThat(reponses).extracting(Reponse::statut).containsOnly(201);
        assertThat(get(proprietaire, commandes(entreprise)).corps().get("totalElements").asInt()).isEqualTo(1);
        assertThat(notifications(proprietaire).stream().filter(n -> n.startsWith("Nouvelle commande"))).hasSize(1);

        String commande = "/api/orders/" + reponses.getFirst().id() + "/status";
        List<Reponse> decisions = ensemble(
                () -> put(proprietaire, commande, Map.of("status", "ACCEPTED")),
                () -> put(proprietaire, commande, Map.of("status", "REJECTED", "message", "Plus de farine")));
        assertThat(decisions).extracting(Reponse::statut).containsExactlyInAnyOrder(200, 409);
    }

    @Test
    @DisplayName("on ne ferme pas une activité, ni une entreprise, tant que des clients attendent")
    void fermeture() {
        UUID entreprise = activite(proprietaire, "Fermeture", "BOUTIQUE");
        UUID pain = service(proprietaire, entreprise, Map.of("name", "Pain", "priceType", "fixed", "priceMin", 500));
        UUID commande = post(cliente, commandes(entreprise), demande("ORDER", pain, Map.of())).attendre(201).id();

        assertThat(delete(proprietaire, "/api/organizations/" + entreprise + "/activity").attendre(409).corps().get("error").asText())
                .isEqualTo("OPEN_ORDERS");
        delete(proprietaire, "/api/organizations/" + entreprise).attendre(409);
        put(proprietaire, "/api/orders/" + commande + "/status", Map.of("status", "REJECTED", "message", "Nous fermons")).attendre(200);
        delete(proprietaire, "/api/organizations/" + entreprise).attendre(204);
        assertThat(application(entreprise)).as("fermée aussi dans le moteur").isNull();
        assertThat(get(cliente, "/api/orders/" + commande).attendre(200).corps().get("organizationName").asText()).isEqualTo("Fermeture");
        post(cliente, commandes(entreprise), demande("ORDER", pain, Map.of())).attendre(404);
    }

    @Test
    @DisplayName("l'administration voit l'activité de la plateforme")
    void administration() {
        Compte admin = administrateur();
        long avant = get(admin, "/api/admin/dashboard/stats").attendre(200).corps().get("ordersThisMonth").asLong();
        UUID entreprise = activite(proprietaire, "Statistiques", "BOUTIQUE");
        UUID pain = service(proprietaire, entreprise, Map.of("name", "Pain", "priceType", "fixed", "priceMin", new BigDecimal("500")));
        post(cliente, commandes(entreprise), demande("ORDER", pain, Map.of())).attendre(201);
        JsonNode apres = get(admin, "/api/admin/dashboard/stats").corps();
        assertThat(apres.get("ordersThisMonth").asLong()).isEqualTo(avant + 1);
        assertThat(apres.get("activeActivities").asLong()).isPositive();
    }
}
