package com.businessbook.backend.adapter.in.web;

import com.businessbook.backend.support.IntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Fichiers déposés")
class FichierIT extends IntegrationTest {

    private static final byte[] CONTENU = {1, 2, 3};

    @Test
    @DisplayName("une image est publique ; une page web ou un fichier trop lourd est refusé")
    void depot() {
        Compte compte = compte();
        String image = envoyer(compte, "/api/uploads/services", "Photo.PNG", CONTENU).attendre(200).corps().get("url").asText();
        var lue = fichier(null, image);
        assertThat(lue.getStatus().value()).isEqualTo(200);
        assertThat(lue.getResponseHeaders().getContentType()).isEqualTo(MediaType.IMAGE_PNG);
        assertThat(lue.getResponseHeaders().getCacheControl()).contains("public");
        assertThat(lue.getResponseBody()).isEqualTo(CONTENU);

        envoyer(compte, "/api/uploads/services", "piege.html", CONTENU).attendre(400);
        envoyer(compte, "/api/uploads/services", "piege.svg", CONTENU).attendre(400);
        envoyer(compte, "/api/uploads/services", "sans-extension", CONTENU).attendre(400);
        envoyer(compte, "/api/uploads/services", "lourde.jpg", new byte[11 * 1024 * 1024]).attendre(413);
        envoyer(null, "/api/uploads/services", "photo.png", CONTENU).attendre(401);
    }

    @Test
    @DisplayName("les photos gardent l'ordre choisi par leur entreprise, et une nouvelle se place à la fin")
    void galerie() {
        Compte proprietaire = compte(), voisin = compte();
        UUID entreprise = entreprise(proprietaire, "Photos " + UUID.randomUUID());
        UUID autre = entreprise(voisin, "Voisin " + UUID.randomUUID());
        String base = "/api/organizations/" + entreprise, rangement = "/api/media/reorder?type=organization&ownerId=";
        envoyer(proprietaire, base + "/media", "catalogue.pdf", CONTENU).attendre(400);
        List<String> ids = Stream.of("a.jpg", "b.jpg", "c.jpg")
                .map(nom -> envoyer(proprietaire, base + "/media", nom, CONTENU).attendre(201).corps().get("id").asText()).toList();
        assertThat(ordre(base)).isEqualTo(ids);

        List<String> choisi = List.of(ids.get(2), ids.get(0), ids.get(1));
        post(proprietaire, rangement + entreprise, choisi).attendre(200);
        assertThat(ordre(base)).isEqualTo(choisi);

        // Le voisin a le droit de ranger ses photos, pas celles des autres.
        post(voisin, rangement + autre, ids).attendre(200);
        post(voisin, rangement + entreprise, ids).attendre(403);
        assertThat(ordre(base)).isEqualTo(choisi);
    }

    private List<String> ordre(String base) {
        return get(null, base + "/gallery").attendre(200).corps().findValuesAsText("id");
    }

    @Test
    @DisplayName("une pièce de vérification n'est lisible que par l'entreprise et l'administration")
    void piecePrivee() {
        Compte proprietaire = compte();
        UUID entreprise = entreprise(proprietaire, "Entreprise vérifiée " + UUID.randomUUID());
        String piece = envoyer(proprietaire, "/api/uploads/verification", "rccm.pdf", CONTENU).attendre(200).corps().get("url").asText();
        post(proprietaire, "/api/organizations/" + entreprise + "/verification",
                Map.of("documentType", "BUSINESS_LICENSE", "fileUrl", piece, "fileName", "rccm.pdf")).attendre(201);

        assertThat(fichier(null, piece).getStatus().value()).isEqualTo(403);
        assertThat(fichier(compte(), piece).getStatus().value()).isEqualTo(403);
        var lue = fichier(proprietaire, piece);
        assertThat(lue.getStatus().value()).isEqualTo(200);
        assertThat(lue.getResponseHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PDF);
        assertThat(lue.getResponseHeaders().getCacheControl()).contains("no-store");
        assertThat(fichier(administrateur(), piece).getStatus().value()).isEqualTo(200);
    }
}
