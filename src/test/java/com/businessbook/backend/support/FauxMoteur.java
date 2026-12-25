package com.businessbook.backend.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

/**
 * Business Core réduit à son contrat ({@code docs/architecture/plateforme-business-book.md}), pour vérifier ce que
 * Business Book en fait. Il sait aussi tomber en panne, et exécuter une demande puis perdre sa réponse.
 */
public final class FauxMoteur {

    public static final FauxMoteur INSTANCE = new FauxMoteur();
    public static final String CLE = "cle-de-test";

    private static final Map<String, List<String>> MODELES = Map.of(
            "BOUTIQUE", List.of("commande", "devis"), "RESTAURANT", List.of("commande", "reservation"),
            "BEAUTE", List.of("reservation", "commande"), "AUTRE", List.of("commande", "reservation", "devis"));

    public static final class Application {
        final UUID id = UUID.randomUUID();
        final UUID tenant = UUID.randomUUID();
        UUID organisation;
        String nom;
        String modele;
        String cycleVie = "ACTIVE";
        List<Map<String, Object>> agenda = new ArrayList<>();
        final List<Map<String, Object>> regles = new ArrayList<>();
        public final Map<UUID, JsonNode> offres = new ConcurrentHashMap<>();
        /** Identifiant de réservation → début du créneau. */
        public final Map<UUID, OffsetDateTime> reservations = new ConcurrentHashMap<>();
        public final Map<String, Map<String, Object>> resultats = new LinkedHashMap<>();
    }

    private static final class Refus extends RuntimeException {
        final int statut;
        final String regle;

        Refus(int statut, String regle, String detail) {
            super(detail);
            this.statut = statut;
            this.regle = regle;
        }
    }

    private final ObjectMapper json = new ObjectMapper();
    private final HttpServer serveur;
    private final Map<UUID, Application> parOrganisation = new ConcurrentHashMap<>();

    public volatile boolean enPanne;
    /** La prochaine opération est exécutée mais sa réponse n'arrive pas. */
    public volatile boolean perdreReponse;
    public volatile int places = 1;

    private FauxMoteur() {
        try {
            serveur = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        serveur.createContext("/", this::traiter);
        serveur.setExecutor(Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r, "faux-moteur");
            t.setDaemon(true);
            return t;
        }));
        serveur.start();
    }

    public String adresse() {
        return "http://127.0.0.1:" + serveur.getAddress().getPort();
    }

    public void reparer() {
        enPanne = false;
        perdreReponse = false;
        places = 1;
    }

    public Application application(UUID organisationKernel) {
        return parOrganisation.get(organisationKernel);
    }

    private void traiter(HttpExchange echange) throws IOException {
        int statut = 200;
        Object corps;
        try {
            if (enPanne) {
                throw new Refus(503, null, "en panne");
            }
            String chemin = echange.getRequestURI().getPath();
            byte[] recu = echange.getRequestBody().readAllBytes();
            JsonNode demande = recu.length == 0 ? json.nullNode() : json.readTree(recu);
            if (chemin.equals("/v1/activations")) {
                corps = activer(echange, demande);
            } else if (!CLE.equals(echange.getRequestHeaders().getFirst("X-BC-Platform-Key"))) {
                throw new Refus(401, null, "Clé de plateforme invalide");
            } else {
                corps = synchronise(echange, chemin.substring("/v1/platform".length()), demande);
            }
        } catch (Refus refus) {
            statut = refus.statut;
            Map<String, Object> probleme = new HashMap<>(Map.of("status", statut, "detail", refus.getMessage()));
            if (refus.regle != null) {
                probleme.put("violatedRule", refus.regle);
            }
            corps = probleme;
        } catch (RuntimeException e) {
            statut = 500;
            corps = Map.of("detail", e.toString());
        }
        byte[] envoye = corps == null ? new byte[0] : json.writeValueAsBytes(corps);
        echange.getResponseHeaders().add("Content-Type", statut < 400 ? "application/json" : "application/problem+json");
        echange.sendResponseHeaders(corps == null ? 204 : statut, corps == null ? -1 : envoye.length);
        try (var sortie = echange.getResponseBody()) {
            sortie.write(envoye);
        }
    }

    private Object activer(HttpExchange echange, JsonNode demande) {
        String jeton = echange.getRequestHeaders().getFirst("Authorization");
        if (jeton == null || !jeton.startsWith("Bearer ")) {
            throw new Refus(401, null, "Session requise");
        }
        String modele = demande.get("modele").asText();
        if (!MODELES.containsKey(modele)) {
            throw new Refus(400, null, "Modèle d'activité inconnu : " + modele);
        }
        UUID organisation = UUID.fromString(demande.get("organizationId").asText());
        Application a = parOrganisation.computeIfAbsent(organisation, id -> {
            Application nouvelle = new Application();
            nouvelle.organisation = id;
            nouvelle.nom = demande.get("nom").asText();
            nouvelle.modele = modele;
            if (MODELES.get(modele).contains("reservation")) {
                nouvelle.agenda = new ArrayList<>(IntStream.rangeClosed(1, 7).mapToObj(jour -> Map.<String, Object>of(
                        "jour", jour, "debut", "09:00:00", "fin", "12:00:00", "pasMinutes", 60, "places", places)).toList());
            }
            return nouvelle;
        });
        return fiche(a);
    }

    private synchronized Object synchronise(HttpExchange echange, String chemin, JsonNode demande) {
        String[] m = chemin.substring(1).split("/");
        String methode = echange.getRequestMethod();
        if (chemin.equals("/templates")) {
            return MODELES.entrySet().stream().map(e -> Map.of("code", e.getKey(), "nom", e.getKey().toLowerCase(),
                    "description", "", "operations", e.getValue())).toList();
        }
        if (m[0].equals("organizations")) {
            return List.of(Map.of("id", UUID.randomUUID(), "nom", "Caisse", "siteWebUrl", "https://caisse.exemple.cm"));
        }
        Application a = parOrganisation.values().stream().filter(x -> x.id.toString().equals(m[1])
                        && x.tenant.toString().equals(echange.getRequestHeaders().getFirst("X-BC-Tenant-Id")))
                .findFirst().orElseThrow(() -> new Refus(404, null, "Aucune activité ouverte par la plateforme"));
        String suite = m.length > 2 ? m[2] : "";
        switch (methode + " " + suite) {
            case "GET " -> {
                return fiche(a);
            }
            case "DELETE " -> parOrganisation.remove(a.organisation);
            case "PUT lifecycle" -> a.cycleVie = demande.get("cycleVie").asText();
            case "PUT offers" -> demande.get("articles").forEach(o -> a.offres.put(UUID.fromString(o.get("id").asText()), o));
            case "DELETE offers" -> a.offres.remove(UUID.fromString(m[3]));
            case "PUT schedule" -> {
                a.agenda = new ArrayList<>();
                demande.get("plages").forEach(p -> a.agenda.add(json.convertValue(p, Map.class)));
                return a.agenda;
            }
            case "GET slots" -> {
                LocalDate jour = LocalDate.parse(echange.getRequestURI().getQuery().replaceAll(".*date=([0-9-]+).*", "$1"));
                return IntStream.range(9, 12).mapToObj(h -> OffsetDateTime.parse(jour + "T%02d:00:00+01:00".formatted(h)))
                        .map(d -> Map.of("debut", d.toString(), "fin", d.plusHours(1).toString(),
                                "placesLibres", places - prises(a, d))).toList();
            }
            case "POST rules" -> {
                if (demande.get("seuil").decimalValue().signum() <= 0) {
                    throw new Refus(400, null, "Le seuil doit être un nombre positif.");
                }
                Map<String, Object> regle = new HashMap<>(json.convertValue(demande, Map.class));
                regle.put("id", UUID.randomUUID().toString());
                a.regles.add(regle);
                return regle;
            }
            case "DELETE rules" -> a.regles.removeIf(r -> r.get("id").equals(m[3]));
            case "POST operations" -> {
                Object resultat = executer(a, m[3].replace(":execute", ""),
                        echange.getRequestHeaders().getFirst("Idempotency-Key"), demande.get("parametres"));
                if (perdreReponse) {
                    perdreReponse = false;
                    throw new IllegalStateException("réponse perdue");
                }
                return resultat;
            }
            case "POST bookings" -> a.reservations.remove(UUID.fromString(m[3].replace(":cancel", "")));
            case "GET traces" -> {
                return List.copyOf(a.resultats.values()).reversed().stream().map(r -> Map.of("id", r.get("traceId"),
                        "operationNom", r.get("operation"), "statut", "COMPLETEE", "creeLe", Instant.now().toString(),
                        "details", r.get("details"))).toList();
            }
            default -> throw new Refus(404, null, "Route inconnue : " + methode + " " + chemin);
        }
        return null;
    }

    private int prises(Application a, OffsetDateTime debut) {
        return (int) a.reservations.values().stream().filter(d -> d.isEqual(debut)).count();
    }

    private Map<String, Object> executer(Application a, String operation, String cle, JsonNode p) {
        if (a.resultats.containsKey(cle)) {
            return a.resultats.get(cle);
        }
        if (!a.cycleVie.equals("ACTIVE")) {
            throw new Refus(409, "ENTREPRISE_NON_ACTIVE", "Cette activité est en pause : aucune opération n'est possible.");
        }
        int quantite = p.get("quantite").asInt();
        Map<String, Object> details = new HashMap<>(Map.of("quantite", quantite));
        if (p.hasNonNull("offreId") && !operation.equals("devis")) {
            JsonNode offre = a.offres.get(UUID.fromString(p.get("offreId").asText()));
            if (offre == null) {
                throw new Refus(404, null, "Offre introuvable pour cette application");
            }
            if (offre.get("formePrix").asText().equals("FIXE")) {
                chiffrer(a, operation, p, quantite, offre.get("prix").decimalValue(), details);
            }
        }
        if (operation.equals("reservation")) {
            OffsetDateTime debut = OffsetDateTime.parse(p.get("creneau").asText());
            if (debut.isBefore(OffsetDateTime.now())) {
                throw new Refus(422, "CRENEAU_PASSE", "Ce créneau est déjà passé.");
            }
            if (prises(a, debut) >= places) {
                throw new Refus(409, "CRENEAU_COMPLET", "Il ne reste plus assez de places sur ce créneau.");
            }
            UUID reservation = UUID.randomUUID();
            a.reservations.put(reservation, debut);
            details.put("reservationId", reservation);
            details.put("creneau", debut.toString());
            details.put("creneauFin", debut.plusHours(1).toString());
        }
        Map<String, Object> resultat = Map.of("statut", "COMPLETEE", "traceId", UUID.randomUUID(),
                "operation", operation, "details", details);
        a.resultats.put(cle, resultat);
        return resultat;
    }

    private void chiffrer(Application a, String operation, JsonNode p, int quantite, BigDecimal prix, Map<String, Object> details) {
        if (p.hasNonNull("prixAttendu") && p.get("prixAttendu").decimalValue().compareTo(prix) != 0) {
            throw new Refus(409, "PRIX_MODIFIE", "Le prix de cette offre a changé");
        }
        BigDecimal montant = prix.multiply(BigDecimal.valueOf(quantite));
        List<Map<String, Object>> effets = new ArrayList<>();
        for (Map<String, Object> regle : a.regles) {
            BigDecimal seuil = new BigDecimal(regle.get("seuil").toString());
            if (!regle.get("operation").equals(operation)) {
                continue;
            }
            switch (regle.get("type").toString()) {
                case "MONTANT_MINIMUM" -> {
                    if (montant.compareTo(seuil) < 0) {
                        throw new Refus(422, regle.get("id").toString(), "Le montant minimum est de " + seuil + " XAF.");
                    }
                }
                case "REMISE_QUANTITE" -> {
                    if (BigDecimal.valueOf(quantite).compareTo(seuil) >= 0) {
                        BigDecimal remise = new BigDecimal(regle.get("remise").toString());
                        details.put("montantAvantRemise", montant);
                        details.put("remisePourcent", remise);
                        montant = montant.subtract(montant.multiply(remise).movePointLeft(2));
                        effets.add(Map.of("effet", "AJUSTER", "message", "Remise de " + remise + " %"));
                    }
                }
                default -> effets.add(Map.of("effet", "ALERTER", "message", "Montant à surveiller"));
            }
        }
        details.put("prixUnitaire", prix);
        details.put("montant", montant.setScale(4));
        details.put("devise", "XAF");
        if (!effets.isEmpty()) {
            details.put("regles", effets);
        }
    }

    private Map<String, Object> fiche(Application a) {
        return Map.of("id", a.id, "tenantId", a.tenant, "organizationId", a.organisation, "nom", a.nom,
                "modele", a.modele, "modeleNom", a.modele.toLowerCase(), "cycleVie", a.cycleVie,
                "operations", MODELES.get(a.modele), "regles", a.regles, "agenda", a.agenda);
    }
}
