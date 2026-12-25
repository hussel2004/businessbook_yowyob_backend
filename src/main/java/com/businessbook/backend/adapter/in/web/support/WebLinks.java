package com.businessbook.backend.adapter.in.web.support;

import com.businessbook.backend.infrastructure.exception.ValidationException;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Adresses saisies par un utilisateur puis affichées à d'autres comme des liens.
 *
 * <p>Un lien « javascript: » s'exécuterait dans la session de la personne qui clique, par exemple un
 * administrateur qui ouvre un justificatif : seuls le web et les fichiers du site sont acceptés.
 */
public final class WebLinks {

    private static final Pattern HOTE_ET_PORT = Pattern.compile("[\\w.-]+:\\d+(/.*)?");

    private WebLinks() {
    }

    /** Site ou page web. « www.exemple.cm » devient « https://www.exemple.cm ». */
    public static String site(String adresse) {
        String propre = fichier(adresse);
        return propre == null || propre.isEmpty() || propre.startsWith("/") || estWeb(propre) ? propre : "https://" + propre;
    }

    /** Fichier déposé : adresse web ou chemin du site, laissé tel quel. */
    public static String fichier(String adresse) {
        if (adresse == null) {
            return null;
        }
        String propre = adresse.trim();
        if (propre.contains(":") && !propre.startsWith("/") && !estWeb(propre) && !HOTE_ET_PORT.matcher(propre).matches()) {
            throw new ValidationException("Adresse web invalide : elle doit commencer par http:// ou https://");
        }
        return propre;
    }

    private static boolean estWeb(String adresse) {
        String debut = adresse.toLowerCase(Locale.ROOT);
        return debut.startsWith("http://") || debut.startsWith("https://");
    }
}
