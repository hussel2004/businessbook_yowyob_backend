package com.businessbook.backend.infrastructure.kernel;

import com.businessbook.backend.adapter.in.web.dto.RegisterRequest;
import com.businessbook.backend.adapter.in.web.dto.kernel.DiscoverContextsRequest;
import com.businessbook.backend.adapter.in.web.dto.kernel.SelectContextRequest;
import com.businessbook.backend.infrastructure.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.reactive.MockClientHttpRequest;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Connexion et comptes confiés au kernel")
class KernelAuthServiceTest {

    private static final String DEUX_COMPTES = """
            {"success":true,"data":{"selectionToken":"%s","contexts":[
              {"contextId":"c1","tenantId":"t1","username":"awa"},{"contextId":"c2","tenantId":"t2","username":"awa2"}]}}""";

    /** Ce que le service a demandé au kernel : chemin, espace, corps. */
    private final List<String> demandes = new ArrayList<>();
    private int jetons;

    private KernelAuthService kernel(Function<String, Mono<ClientResponse>> reponses) {
        return new KernelAuthService(WebClient.builder().baseUrl("http://kernel").exchangeFunction(requete -> {
            String chemin = requete.url().getPath().replace("/api/auth/", "");
            String espace = requete.headers().getFirst("X-Tenant-Id");
            demandes.add(chemin + (espace == null ? "" : "@" + espace) + " " + corps(requete));
            return reponses.apply(chemin);
        }).build());
    }

    private static String corps(ClientRequest requete) {
        MockClientHttpRequest lu = new MockClientHttpRequest(requete.method(), requete.url());
        requete.writeTo(lu, ExchangeStrategies.withDefaults()).block();
        return lu.getBodyAsString().block();
    }

    private static Mono<ClientResponse> json(HttpStatus statut, String corps) {
        return Mono.just(ClientResponse.create(statut).header("Content-Type", MediaType.APPLICATION_JSON_VALUE).body(corps).build());
    }

    private static final String FAIT = "{\"success\":true,\"data\":{\"challengeTokenPreview\":\"secret\"}}";

    private static boolean refus(Throwable e, HttpStatus statut, String code, String message) {
        return e instanceof BusinessException b && b.getStatus() == statut && b.getErrorCode().equals(code) && b.getMessage().equals(message);
    }

    @Test
    @DisplayName("un refus est le même, qu'il arrive en 4xx ou en 200")
    void refusSousDeuxFormes() {
        String corps = "{\"success\":false,\"message\":\"Adresse non vérifiée\",\"errorCode\":\"EMAIL_NOT_VERIFIED\"}";
        StepVerifier.create(kernel(c -> json(HttpStatus.OK, corps)).selectContext(new SelectContextRequest("j", "c")))
                .expectErrorMatches(e -> refus(e, HttpStatus.BAD_REQUEST, "EMAIL_NOT_VERIFIED", "Adresse non vérifiée")).verify();
        StepVerifier.create(kernel(c -> json(HttpStatus.FORBIDDEN, corps)).selectContext(new SelectContextRequest("j", "c")))
                .expectErrorMatches(e -> refus(e, HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED", "Adresse non vérifiée")).verify();
    }

    @Test
    @DisplayName("un kernel en panne ou injoignable se dit, sans détail technique")
    void panne() {
        DiscoverContextsRequest demande = new DiscoverContextsRequest("awa@exemple.cm", "secret");
        StepVerifier.create(kernel(c -> json(HttpStatus.INTERNAL_SERVER_ERROR, "boum")).discoverContexts(demande))
                .expectErrorMatches(e -> e instanceof BusinessException b && b.getErrorCode().equals("KERNEL_UNAVAILABLE")
                        && b.getStatus() == HttpStatus.SERVICE_UNAVAILABLE && !b.getMessage().contains("boum")).verify();
        StepVerifier.create(kernel(c -> Mono.error(new WebClientRequestException(new IOException("refusé"), HttpMethod.POST,
                        URI.create("http://kernel"), new HttpHeaders()))).discoverContexts(demande))
                .expectErrorMatches(e -> e instanceof BusinessException b && b.getErrorCode().equals("KERNEL_UNAVAILABLE")).verify();
    }

    @Test
    @DisplayName("un lien part pour chaque compte, chacun avec son propre jeton de sélection")
    void unLienParCompte() {
        KernelAuthService kernel = kernel(c -> json(HttpStatus.OK, c.equals("forgot-password") ? DEUX_COMPTES.formatted("j" + ++jetons) : FAIT));
        StepVerifier.create(kernel.sendPasswordReset("awa@exemple.cm")).verifyComplete();
        assertThat(demandes).filteredOn(d -> d.startsWith("password-reset/issue")).hasSize(2)
                .anyMatch(d -> d.contains("j1") && d.contains("c1")).anyMatch(d -> d.contains("j2") && d.contains("c2"));

        demandes.clear();
        StepVerifier.create(kernel.sendEmailVerification("awa@exemple.cm")).verifyComplete();
        assertThat(demandes).filteredOn(d -> d.startsWith("email-verification/resend"))
                .extracting(d -> d.split(" ")[0]).containsExactly("email-verification/resend@t1", "email-verification/resend@t2");
    }

    @Test
    @DisplayName("une adresse inconnue reçoit la même réponse, mais une panne se voit")
    void discretion() {
        StepVerifier.create(kernel(c -> json(HttpStatus.NOT_FOUND, "{\"success\":false,\"message\":\"Compte inconnu\"}"))
                .sendPasswordReset("personne@exemple.cm")).verifyComplete();
        StepVerifier.create(kernel(c -> json(HttpStatus.OK, "{\"success\":true,\"data\":{\"contexts\":[]}}"))
                .sendPasswordReset("personne@exemple.cm")).verifyComplete();
        // Le premier compte refuse (adresse déjà confirmée) : le second reçoit quand même son lien
        demandes.clear();
        StepVerifier.create(kernel(c -> c.equals("forgot-password") ? json(HttpStatus.OK, DEUX_COMPTES.formatted("j"))
                : json(HttpStatus.CONFLICT, "{\"success\":false}")).sendEmailVerification("awa@exemple.cm")).verifyComplete();
        assertThat(demandes).filteredOn(d -> d.startsWith("email-verification")).hasSize(2);
        StepVerifier.create(kernel(c -> json(HttpStatus.BAD_GATEWAY, "")).sendPasswordReset("awa@exemple.cm"))
                .expectError(BusinessException.class).verify();
    }

    @Test
    @DisplayName("l'inscription demande toujours un compte BUSINESS et ne rend rien")
    void inscription() {
        StepVerifier.create(kernel(c -> json(HttpStatus.OK, FAIT)).signUp(
                new RegisterRequest("awa@exemple.cm", "Motdepasse1!", "awa", "Awa", "Ngono", null, "VISITOR"))).verifyComplete();
        assertThat(demandes).singleElement().asString().contains("\"accountType\":\"BUSINESS\"").contains("\"username\":\"awa\"");
    }
}
