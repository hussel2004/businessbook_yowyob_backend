package com.businessbook.backend.support;

import com.businessbook.backend.infrastructure.kernel.KernelFileStorageService;
import com.businessbook.backend.infrastructure.kernel.KernelPaymentService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.EntityExchangeResult;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Application complète sur une vraie base PostgreSQL ({@code businessbook_test}). Seule la vérification
 * de signature du jeton est remplacée : les tests n'ont pas de kernel. Le moteur Business Core est simulé par
 * {@link FauxMoteur}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient(timeout = "PT60S")
@ActiveProfiles("test")
public abstract class IntegrationTest {

    protected static final String ADMIN = "ROLE_BUSINESSBOOK_PLATFORM_ADMIN";
    protected static final FauxMoteur moteur = FauxMoteur.INSTANCE;

    @DynamicPropertySource
    static void adresseDuMoteur(DynamicPropertyRegistry registre) {
        registre.add("engine.base-url", moteur::adresse);
        registre.add("engine.platform-key", () -> FauxMoteur.CLE);
    }

    @MockBean
    private ReactiveJwtDecoder kernelJwtDecoder;

    /** L'argent passe par le kernel : aucun test n'encaisse vraiment. */
    @MockBean
    protected KernelPaymentService paiements;

    /** Les fichiers partent au kernel ; la copie locale de l'annuaire, elle, est réelle. */
    @MockBean
    protected KernelFileStorageService fichiers;

    @Autowired
    private WebTestClient http;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    protected DatabaseClient db;

    public record Compte(UUID id, String jeton) {
    }

    public record Reponse(int statut, JsonNode corps) {
        public Reponse attendre(int attendu) {
            assertThat(statut).as("réponse %s", corps).isEqualTo(attendu);
            return this;
        }

        public UUID id() {
            return UUID.fromString(corps.get("id").asText());
        }
    }

    /** Nouvel utilisateur, tel que le kernel le décrirait dans son jeton. */
    protected Compte compte(String... permissions) {
        UUID id = UUID.randomUUID();
        String jeton = "jeton-" + id;
        when(kernelJwtDecoder.decode(jeton)).thenReturn(Mono.just(Jwt.withTokenValue(jeton)
                .header("alg", "RS256")
                .subject(id.toString())
                .claim("tid", UUID.randomUUID().toString())
                .claim("permissions", List.of(permissions))
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(900))
                .build()));
        return new Compte(id, jeton);
    }

    protected Reponse get(Compte compte, String uri) {
        return appeler(compte, HttpMethod.GET, uri, null);
    }

    protected Reponse post(Compte compte, String uri, Object corps) {
        return appeler(compte, HttpMethod.POST, uri, corps);
    }

    protected Reponse put(Compte compte, String uri, Object corps) {
        return appeler(compte, HttpMethod.PUT, uri, corps);
    }

    protected Reponse delete(Compte compte, String uri) {
        return appeler(compte, HttpMethod.DELETE, uri, null);
    }

    /** Dépose un fichier comme le fait le site. */
    protected Reponse envoyer(Compte compte, String uri, String nom, byte[] contenu) {
        when(fichiers.uploadFile(any(), any(), any(), any())).thenReturn(Mono.just(UUID.randomUUID()));
        MultipartBodyBuilder formulaire = new MultipartBodyBuilder();
        formulaire.part("file", contenu).filename(nom);
        return lire(uri, requete(compte, HttpMethod.POST, uri).bodyValue(formulaire.build()));
    }

    /** Lit un fichier : seuls le statut et les en-têtes comptent. */
    protected EntityExchangeResult<byte[]> fichier(Compte compte, String uri) {
        return requete(compte, HttpMethod.GET, uri).exchange().expectBody().returnResult();
    }

    private WebTestClient.RequestBodySpec requete(Compte compte, HttpMethod methode, String uri) {
        WebTestClient.RequestBodySpec requete = http.method(methode).uri(uri);
        if (compte != null) {
            requete.header("Authorization", "Bearer " + compte.jeton());
        }
        return requete;
    }

    private Reponse appeler(Compte compte, HttpMethod methode, String uri, Object corps) {
        WebTestClient.RequestBodySpec requete = requete(compte, methode, uri);
        if (corps != null) {
            requete.contentType(MediaType.APPLICATION_JSON).bodyValue(corps);
        }
        return lire(uri, requete);
    }

    private Reponse lire(String uri, WebTestClient.RequestHeadersSpec<?> requete) {
        var resultat = requete.exchange().expectBody().returnResult();
        byte[] contenu = resultat.getResponseBody();
        try {
            return new Reponse(resultat.getStatus().value(), contenu == null || contenu.length == 0
                    ? objectMapper.nullNode() : objectMapper.readTree(contenu));
        } catch (IOException e) {
            throw new AssertionError("Réponse illisible de " + uri, e);
        }
    }

    /** Entreprise créée par la vraie route, donc avec son propriétaire. */
    protected UUID entreprise(Compte proprietaire, String nom) {
        return post(proprietaire, "/api/organizations", Map.of("longName", nom)).attendre(201).id();
    }

    /** Agence avec adresse : c'est elle qui donne sa ville et sa position à l'entreprise. */
    protected void agence(Compte proprietaire, UUID entreprise, String ville, double latitude, double longitude) {
        post(proprietaire, "/api/organizations/" + entreprise + "/agencies", Map.of(
                "name", "Agence de " + ville, "agencyType", "office", "isHeadquarters", true,
                "address", Map.of("streetLine1", "Rue du test", "city", ville,
                        "latitude", latitude, "longitude", longitude))).attendre(201);
    }

    /** Entreprise connue du kernel, dont l'activité en ligne est ouverte. */
    protected UUID activite(Compte proprietaire, String nom, String modele) {
        UUID entreprise = entreprise(proprietaire, nom);
        rattacherAuKernel(entreprise);
        post(proprietaire, "/api/organizations/" + entreprise + "/activity/activate", Map.of("template", modele)).attendre(200);
        return entreprise;
    }

    /** Ce que fait normalement la synchronisation avec le kernel, absent des tests. */
    protected UUID rattacherAuKernel(UUID entreprise) {
        UUID organisation = UUID.randomUUID();
        db.sql("UPDATE organization SET kernel_org_id = :kernel WHERE id = :id")
                .bind("kernel", organisation).bind("id", entreprise).then().block();
        return organisation;
    }

    protected FauxMoteur.Application application(UUID entreprise) {
        return moteur.application(db.sql("SELECT kernel_org_id FROM organization WHERE id = :id").bind("id", entreprise)
                .map(r -> r.get("kernel_org_id", UUID.class)).one().block());
    }

    protected UUID service(Compte proprietaire, UUID entreprise, Map<String, Object> service) {
        return post(proprietaire, "/api/organizations/" + entreprise + "/services", service).attendre(201).id();
    }

    /** Fait entrer un compte dans l'équipe, invitation et acceptation comprises. */
    protected void embaucher(Compte proprietaire, UUID entreprise, Compte employe, String role) {
        String adresse = "employe-" + employe.id() + "@exemple.cm";
        db.sql("UPDATE actor SET email = :adresse WHERE id = :id")
                .bind("adresse", adresse).bind("id", acteur(employe)).then().block();
        UUID invitation = post(proprietaire, "/api/organizations/" + entreprise + "/members/invite",
                Map.of("email", adresse, "role", role)).attendre(201).id();
        post(employe, "/api/invitations/" + invitation + "/accept", null).attendre(204);
    }

    protected Compte administrateur() {
        return compte(ADMIN, "BUSINESSBOOK_PLATFORM_ADMIN");
    }

    protected UUID acteur(Compte compte) {
        return UUID.fromString(get(compte, "/api/auth/me").attendre(200).corps().get("actorId").asText());
    }
}
